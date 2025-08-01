package videoservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import videoservice.Video;
import videoservice.service.R2Service;
import videoservice.service.VideoService;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class R2Controller {

    @Autowired
    private final R2Service r2Service;
    @Autowired
    private VideoService videoService;

    public record PresignedUrlResponse(String url, String objectKey) {
    }

    @PostMapping("api/r2/presigned-url")
    public ResponseEntity<PresignedUrlResponse> generatePresignedUrl(
            @RequestParam String fileName,
            @RequestParam String contentType
    ) {
        String fileExtension = fileName.substring(fileName.lastIndexOf("."));
        String objectKey = "uploads/" + UUID.randomUUID() + fileExtension;

        String presignedUrl = r2Service.generatePresignedUrl(objectKey, Duration.ofMinutes(20), contentType);
        return ResponseEntity.ok(new PresignedUrlResponse(presignedUrl, objectKey));
    }

    @PostMapping("api/r2/presigned-view")
    public ResponseEntity<PresignedUrlResponse> generatePresignedUrlForViewing(
            @RequestParam String m3u8Key,
            @RequestParam(required = false, defaultValue = "application/octet-stream") String contentType
    ) {
        String presignedUrl = r2Service.generatePresignedUrl(m3u8Key, Duration.ofMinutes(20), contentType);
        return ResponseEntity.ok(new PresignedUrlResponse(presignedUrl, m3u8Key));
    }

    @GetMapping("api/r2/presigned-streaming")
    public ResponseEntity<String> generateStreamingUrl(@RequestParam Long id) {
        try {
            Video video = videoService.getVideoById(id);
            if (video.getM3u8Key() == null || video.getM3u8Key().isEmpty()) {
                return ResponseEntity.badRequest().body("Video not ready for streaming");
            }
            String modifiedPlaylist = r2Service.getModifiedPlaylist(video.getM3u8Key(), Duration.ofMinutes(30));
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.apple.mpegurl"))
                    .body(modifiedPlaylist);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
