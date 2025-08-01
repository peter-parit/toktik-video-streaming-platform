package videoservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import videoservice.DTO.NotificationBody;
import videoservice.service.NotificationService;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @DeleteMapping("/api/notification/clear")
    public ResponseEntity<Void> clearUnread(@RequestParam String userId) {
        notificationService.clear(userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/notification/clear-by-id")
    public ResponseEntity<Void> clearById(@RequestParam String username, @RequestParam String notificationId) {
        notificationService.removeNotificationById(username, notificationId);
        return ResponseEntity.noContent().build();
    }

    //TODO: send to all subscribed users??
    @PostMapping("/api/notification/save")
    public ResponseEntity<Void> saveNotification(@RequestBody NotificationBody notification,
                                                 @RequestParam String username) {
        notificationService.save(username, notification);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/notification/get-notifs")
    public List<NotificationBody> getNotifications(@RequestParam String username) {
        return notificationService.getAllNotifications(username);
    }
}

