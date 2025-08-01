package videoservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import videoservice.DTO.CommentBody;
import videoservice.DTO.NotificationBody;
import videoservice.Video;
import videoservice.component.RedisMessagePublisher;
import videoservice.service.CommentService;
import videoservice.service.NotificationService;
import videoservice.service.VideoService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class CommentController {

    @Autowired
    private CommentService commentService;
    @Autowired
    private RedisMessagePublisher redisMessagePublisher;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private VideoService videoService;
    private final RedisTemplate<String, String> redisTemplate;
    private String makePrefix(Long videoId) {
        return "subscribers:" + videoId;
    }

    @PutMapping("/api/comments/upload-comment")
    public void uploadComment(@RequestParam Long videoId,
                                 @RequestParam String username,
                                 @RequestParam String comment) {
        LocalDateTime uploadTime = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        String author = commentService.saveComment(videoId, username, comment, uploadTime);
        Video video = videoService.getVideoById(videoId);

        String SUBSCRIBERS_PREFIX = makePrefix(videoId);
        List<String> subscribers = redisTemplate.opsForList().range(SUBSCRIBERS_PREFIX, 0, -1);

        if (subscribers == null || !subscribers.contains(username)) {
            redisTemplate.opsForList().leftPush(SUBSCRIBERS_PREFIX, username);
        }

        if (subscribers == null) {
            subscribers = new ArrayList<>();
        }

        if (!subscribers.contains(author)) {
            subscribers.add(author);
        }

        subscribers = subscribers.stream().distinct().collect(Collectors.toList());

        for (String subscriber : subscribers) {
            if (!subscriber.equals(username)) {
                NotificationBody notif = NotificationBody.builder()
                        .notificationType("comment")
                        .notificationId("" + UUID.randomUUID())
                        .videoId(videoId)
                        .comment(comment)
                        .username(username)
                        .message(username + " commented on: " + video.getTitle())
                        .author(author)
                        .subscriber(subscriber)
                        .uploadTime(uploadTime.toString())
                        .build();

                notificationService.save(subscriber, notif);
                redisMessagePublisher.publish(notif);
            }
        }
    }

    @DeleteMapping("/api/comments/unsubscribe")
    public void unsubscribe(@RequestParam Long videoId, @RequestParam String username) {
        String SUBSCRIBERS_PREFIX = makePrefix(videoId);
        redisTemplate.opsForList().remove(SUBSCRIBERS_PREFIX, 0, username);
    }

    @GetMapping("/api/comments/get-comments")
    public ResponseEntity<List<CommentBody>> getAllComments(@RequestParam Long videoId) {
        List<CommentBody> comments = commentService.getAllComments(videoId);
        return ResponseEntity.ok(comments);
    }
}
