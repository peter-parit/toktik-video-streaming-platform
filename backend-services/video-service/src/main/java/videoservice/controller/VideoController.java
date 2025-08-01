package videoservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import videoservice.DTO.NotificationBody;
import videoservice.DTO.RetrievedVideoDTO;
import videoservice.DTO.SimpleResponseDTO;
import videoservice.DTO.VideoListDTO;
import videoservice.Video;
import videoservice.component.RedisMessagePublisher;
import videoservice.service.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class VideoController {

    @Autowired
    private final VideoService videoService;
    @Autowired
    private R2Service r2Service;
    @Autowired
    private RedisMessagePublisher redisMessagePublisher;
    @Autowired
    private LikeService likeService;
    @Autowired
    private ViewCounterService viewCounterService;
    @Autowired
    private NotificationService notificationService;

    @PutMapping("api/video/upload")
    public SimpleResponseDTO uploadVideo(@RequestParam String username, @RequestParam String title, @RequestParam String objectKey,
                                         @RequestParam String status) {
        Video video = new Video(username, title, objectKey, status);
        videoService.upload(video);
        return SimpleResponseDTO.builder()
                .message("Success")
                .success(true)
                .build();
    }

    @PostMapping("api/video/process-video")
    public ResponseEntity<String> processVideo(@RequestParam String videoKey) {
        return videoService.beginProcessing(videoKey);
    }

    @PutMapping("api/video/update-status/{newStatus}")
    public ResponseEntity<?> updateStatus(@PathVariable String newStatus, @RequestParam String username, @RequestParam String title) {
        try {
            Video video = videoService.getVideo(username, title);
            videoService.updateStatus(video, newStatus);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/api/video/exists-by-user")
    public ResponseEntity<Boolean> existsByUser(@RequestParam String username, @RequestParam String title) {
        boolean exists = videoService.existsForUser(username, title);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/api/video/browse-videos")
    public ResponseEntity<List<RetrievedVideoDTO>> getProcessedVideos() {
        return ResponseEntity.ok(r2Service.getAllProcessedVideos());
    }

    @GetMapping("/api/video/get-user-videos")
    public ResponseEntity<List<VideoListDTO>> getUserVideos(@RequestParam String username) {
        return ResponseEntity.ok(videoService.getAllUserVideos(username));
    }

    @PutMapping("/api/video/update-title")
    public ResponseEntity<SimpleResponseDTO> updateVideoTitle(
            @RequestParam String username,
            @RequestParam String oldTitle,
            @RequestParam String newTitle
    ) {
        try {
            videoService.updateVideoTitle(username, oldTitle, newTitle);
            return ResponseEntity.ok(SimpleResponseDTO.builder()
                    .message("Title updated successfully")
                    .success(true)
                    .build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(SimpleResponseDTO.builder()
                    .message(e.getMessage())
                    .success(false)
                    .build());
        }
    }

    @DeleteMapping("/api/video/delete")
    public ResponseEntity<SimpleResponseDTO> deleteVideo(
            @RequestParam String username,
            @RequestParam String title
    ) {
        try {
            videoService.deleteVideo(username, title);
            return ResponseEntity.ok(SimpleResponseDTO.builder()
                    .message("Video deleted successfully")
                    .success(true)
                    .build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(SimpleResponseDTO.builder()
                    .message(e.getMessage())
                    .success(false)
                    .build());
        }
    }

    @PatchMapping("/api/video/increment-view")
    public void incrementView(@RequestParam Long videoId, @RequestParam String username) {

        viewCounterService.queueViewEvent(videoId);

        Long currentViewCount = viewCounterService.getCurrentViewCount(videoId);
        Video video = videoService.getVideoById(videoId);
        NotificationBody notif = NotificationBody.builder()
                .notificationType("view")
                .notificationId("" + UUID.randomUUID())
                .author(video.getUsername())
                .videoId(videoId)
                .value(currentViewCount)
                .message("Someone viewed: " + video.getTitle())
                .build();
        if (!video.getUsername().equals(username)) {
            notificationService.save(video.getUsername(), notif);
        }
            redisMessagePublisher.publish(notif);
    }

    @GetMapping("/api/video/get-view-count")
    public ResponseEntity<Long> getView(@RequestParam Long videoId) {
        Long currentViewCount = viewCounterService.getCurrentViewCount(videoId);
        return ResponseEntity.ok(currentViewCount);
    }

    @GetMapping("/api/video/get-like-count")
    public ResponseEntity<Long> getLike(@RequestParam Long videoId) {
        Video video = videoService.getVideoById(videoId);
        return ResponseEntity.ok(video.getLikeCount());
    }

    @PatchMapping("/api/video/update-like")
    public void updateLike(@RequestParam Long videoId,
                              @RequestParam(value="liked") boolean liked,
                              @RequestParam Long userId,
                              @RequestParam String username) {
        videoService.updateLikeCount(videoId, liked);
        likeService.updateLikes(videoId, userId);
        Video video = videoService.getVideoById(videoId);
        if (liked && !video.getUsername().equals(username)) { // notify likes
            NotificationBody notif = NotificationBody.builder()
                    .notificationType("like")
                    .notificationId("" + UUID.randomUUID())
                    .author(video.getUsername())
                    .videoId(videoId)
                    .message(username + " liked: " + video.getTitle())
                    .value(video.getLikeCount())
                    .build();

            notificationService.save(video.getUsername(), notif);
            redisMessagePublisher.publish(notif);
        } else { // don't notify unlikes
            redisMessagePublisher.publish(
                    NotificationBody.builder()
                            .notificationType("like")
                            .notificationId("" + UUID.randomUUID())
                            .videoId(videoId)
                            .value(video.getLikeCount())
                            .build());
        }
    }

    @GetMapping("/api/video/get-video")
    public ResponseEntity<Map<String, String>> getVideo(@RequestParam Long videoId) {
        Video video = videoService.getVideoById(videoId);

        Map<String, String> response = Map.of(
                "title", video.getTitle(),
                "author", video.getUsername()
        );

        return ResponseEntity.ok(response);
    }

}
