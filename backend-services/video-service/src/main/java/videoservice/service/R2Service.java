package videoservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import videoservice.DTO.RetrievedVideoDTO;
import videoservice.repository.VideoRepository;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class R2Service {

    private final S3Presigner presigner;
    private final S3Client s3Client;
    private final String bucketName = "toktik-videos";
    private final VideoRepository videoRepository;
    private final ViewCounterService viewCounterService;

    public String generatePresignedUrl(String objectKey, Duration duration, String contentType) {
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(duration)
                .putObjectRequest(PutObjectRequest.builder()
                        .bucket(bucketName)
                        .key(objectKey)
                        .contentType(contentType)
                        .build())
                .build();

        PresignedPutObjectRequest request = presigner.presignPutObject(presignRequest);

        return request.url().toString();
    }

    public String generatePresignedUrlForStreaming(String objectKey, Duration duration) {
        PresignedGetObjectRequest presignedRequest = presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                        .signatureDuration(duration)
                        .getObjectRequest(GetObjectRequest.builder()
                                .bucket(bucketName)
                                .key(objectKey)
                                .build())
                        .build());
        return presignedRequest.url().toString();

    }

    public String getModifiedPlaylist(String m3u8Key, Duration duration) {
        // Fetch the m3u8 file from R2
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(m3u8Key)
                .build();
        StringBuilder playlist = new StringBuilder();
        try (var inputStream = s3Client.getObject(getObjectRequest);
             var reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            String m3u8Dir = m3u8Key.substring(0, m3u8Key.lastIndexOf('/') + 1);
            while ((line = reader.readLine()) != null) {
                if (line.endsWith(".ts")) {
                    // Generate presigned URL for .ts file
                    String tsKey = m3u8Dir + line;
                    String presignedTsUrl = generatePresignedUrlForStreaming(tsKey, duration);
                    playlist.append(presignedTsUrl).append("\n");
                } else {
                    playlist.append(line).append("\n");
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to fetch or modify m3u8 playlist: " + e.getMessage());
        }
        return playlist.toString();
    }
    public List<RetrievedVideoDTO> getAllProcessedVideos() {
        List<RetrievedVideoDTO> videos = videoRepository.findAllProcessedVideos();
        return videos.stream().map(video -> {
            String presignedUrl = null;
            if (video.getThumbnailUrl() != null) {
                PresignedGetObjectRequest presignedRequest = presigner.presignGetObject(
                        GetObjectPresignRequest.builder()
                                .signatureDuration(Duration.ofMinutes(20))
                                .getObjectRequest(GetObjectRequest.builder()
                                        .bucket(bucketName)
                                        .key(video.getThumbnailUrl())
                                        .build())
                                .build());
                presignedUrl = presignedRequest.url().toString();
            }
            return new RetrievedVideoDTO(
                    video.getId(),
                    video.getTitle(),
                    presignedUrl,
                    "",
                    video.getUsername(),
                    video.getUploadTime(),
                    viewCounterService.getCurrentViewCount(video.getId()),
                    video.getLikeCount());
        }).collect(Collectors.toList());
    }
}
