package videoservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import videoservice.DTO.*;
import videoservice.Video;
import videoservice.repository.VideoRepository;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoService {

    private final VideoRepository videoRepository;
    private final RestTemplate restTemplate;
    private final S3Presigner presigner;
    private final S3Client s3Client;
    private final String bucketName = "toktik-videos";
    private final RedisTemplate<String, String> redisTemplate;
    private final ViewCounterService viewCounterService;


    @Value("${flask.service.url:http://localhost:5000}")
    private String flaskUrl;

    public void publishNewVideo(RetrievedVideoDTO video) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

            String json = mapper.writeValueAsString(video);
            redisTemplate.convertAndSend("new-video", json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public void upload(Video video) {
        videoRepository.save(video);
    }

    public Video getVideo(String username, String title) {
        return videoRepository.getVideoByUsernameAndTitle(username, title);
    }

    public boolean existsForUser(String username, String title) {
        return videoRepository.getVideoByUsernameAndTitle(username, title) != null;
    }

    public void updateStatus(Video video, String newStatus) {
        video.setStatus(newStatus);
        videoRepository.save(video);
    }

    public ResponseEntity<String> beginProcessing(String videoKey) {
        if (videoKey == null || videoKey.isEmpty()) {
            return ResponseEntity.badRequest().body("videoKey is required");
        }

        // Validate videoKey
        if (!videoKey.matches("^[a-zA-Z0-9_/\\-.]+$")) {
            return ResponseEntity.badRequest().body("Invalid videoKey format");
        }

        try {
            // Call post flask API
            String url = flaskUrl + "/process-video";
            Long videoId = videoRepository.getVideoByObjectKey(videoKey).getId();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            VideoKeyRequest request = new VideoKeyRequest(videoKey, videoId);
            HttpEntity<VideoKeyRequest> entity = new HttpEntity<>(request, headers);
            ResponseEntity<TaskDTO> response = restTemplate.postForEntity(
                    url,
                    entity,
                    TaskDTO.class
            );

            if (response.getStatusCode() != HttpStatus.ACCEPTED) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Failed to begin video processing");
            }

            assert response.getBody() != null;
            String taskId = response.getBody().getTaskId();
            return ResponseEntity.accepted()
                    .body("Task submitted with ID: " + taskId);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error triggering video processing: " + e.getMessage());
        }
    }
    public void updateMetadata(VideoMetadataDTO metadata) {
        Video video = videoRepository.getVideoByObjectKey(metadata.getObjectKey());
        if (video == null) {
            throw new IllegalArgumentException("Video object not found");
        }
        video.setM3u8Key(metadata.getM3u8Key());
        video.setThumbnailKey(metadata.getThumbnailKey());
        video.setConvertedKey(metadata.getConvertedKey());
        videoRepository.save(video);
        updateStatus(video, metadata.getStatus());

        String presignedUrl = generatePresignedThumbnailUrl(video.getThumbnailKey());

        RetrievedVideoDTO dto = new RetrievedVideoDTO(
                video.getId(),
                video.getTitle(),
                presignedUrl,
                "",
                video.getUsername(),
                video.getUploadTime(),
                viewCounterService.getCurrentViewCount(video.getId()),
                video.getLikeCount()
        );

        publishNewVideo(dto);
    }

    private String generatePresignedThumbnailUrl(String thumbnailKey) {
        if (thumbnailKey == null) return null;

        PresignedGetObjectRequest presignedRequest = presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(20))
                        .getObjectRequest(GetObjectRequest.builder()
                                .bucket(bucketName)
                                .key(thumbnailKey)
                                .build())
                        .build()
        );

        return presignedRequest.url().toString();
    }

    public List<VideoListDTO> getAllUserVideos(String username) {
        List<Video> videos = videoRepository.findVideosByUsername(username);
        return videos.stream().map(video -> {
            String thumbnailPresignedUrl = null;
            if (video.getThumbnailKey() != null) {
                PresignedGetObjectRequest presignedRequest = presigner.presignGetObject(
                        GetObjectPresignRequest.builder()
                                .signatureDuration(Duration.ofMinutes(20))
                                .getObjectRequest(GetObjectRequest.builder()
                                        .bucket(bucketName)
                                        .key(video.getThumbnailKey())
                                        .build())
                                .build());
                thumbnailPresignedUrl = presignedRequest.url().toString();
            }
            String key = "video:progress:" + video.getId();
            String progressStr = redisTemplate.opsForValue().get(key);
            int progress;
            try {
                progress = progressStr != null ? Integer.parseInt(progressStr) : 0;
            } catch (NumberFormatException e) {
                progress = 0;
            }
            return new VideoListDTO(
                    video.getId(),
                    video.getTitle(),
                    thumbnailPresignedUrl,
                    video.getM3u8Key(),
                    video.getStatus(),
                    video.getUploadTime() != null ? video.getUploadTime().toString() : null,
                    progress
            );
        }).collect(Collectors.toList());
    }

    public void updateVideoTitle(String username, String oldTitle, String newTitle) {
        Video video = videoRepository.getVideoByUsernameAndTitle(username, oldTitle);
        if (newTitle == null || newTitle.trim().isEmpty()) {
            throw new IllegalArgumentException("New title cannot be empty");
        }
        if (videoRepository.getVideoByUsernameAndTitle(username, newTitle) != null) {
            throw new IllegalArgumentException("A video with the new title already exists");
        }
        video.setTitle(newTitle);
        videoRepository.save(video);
    }

    public void deleteVideo(String username, String title) {
        Video video = videoRepository.getVideoByUsernameAndTitle(username, title);

        deleteR2Object(video.getObjectKey());
        if (video.getM3u8Key() != null) deleteR2Object(video.getM3u8Key());
        if (video.getThumbnailKey() != null) deleteR2Object(video.getThumbnailKey());
        if (video.getConvertedKey() != null) deleteR2Object(video.getConvertedKey());

        videoRepository.delete(video);
    }

    private void deleteR2Object(String key) {
        if (key != null) {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
        }
    }

    public Video getVideoById(Long id) {
        return videoRepository.getVideoById(id);
    }

    public void updateLikeCount(Long videoId, boolean liked) {
        if (liked) {
            videoRepository.incrementLikeCountById(videoId);
        } else {
            videoRepository.decrementLikeCountById(videoId);
        }
    }

    @Transactional
    public void incrementViewCountBatch(Long videoId, Integer increment) {
        Video video = videoRepository.getVideoById(videoId);

        if (video != null) {
            video.setViewCount(video.getViewCount() + increment);
            videoRepository.save(video);
        }
    }
}
