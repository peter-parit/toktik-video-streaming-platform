package videoservice.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationBody {
    private Long videoId;
    private String notificationType;
    private String notificationId;
    private Long value;
    private String comment;
    private String username;
    private String uploadTime;
    private String author;
    private String message;
    private String subscriber;
}
