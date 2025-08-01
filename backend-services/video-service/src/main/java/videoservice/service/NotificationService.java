package videoservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import videoservice.DTO.NotificationBody;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final RedisTemplate<String, Object> redisTemplate;
    private static final String PREFIX = "notifications:unread:";

    public void save(String username, NotificationBody notification) {
        String key = PREFIX + username;
        redisTemplate.opsForList().leftPush(key, notification);
    }

    public void clear(String userId) {
        redisTemplate.delete(PREFIX + userId);
    }

    public void removeNotificationById(String username, String notificationId) {
        String key = PREFIX + username;
        List<Object> notifications = redisTemplate.opsForList().range(key, 0, -1);

        System.out.println(notifications);

        if (notifications == null) return;

        for (Object obj : notifications) {
            if (obj instanceof NotificationBody notif && notif.getNotificationId().equals(notificationId)) {
                System.out.println("Found and removing: " + notif);
                redisTemplate.opsForList().remove(key, 1, notif); // Use exact match
                break;
            }
        }
    }


    public List<NotificationBody> getAllNotifications(String username) {
        String key = PREFIX + username;
        List<Object> rawList = redisTemplate.opsForList().range(key, 0, -1);
        if (rawList == null) return List.of();

        return rawList.stream()
                .filter(obj -> obj instanceof NotificationBody)
                .map(obj -> (NotificationBody) obj)
                .toList();
    }

}

