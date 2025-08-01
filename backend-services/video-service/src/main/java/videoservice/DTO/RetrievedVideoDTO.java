package videoservice.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@AllArgsConstructor
@Getter
public class RetrievedVideoDTO {
    private Long id;
    private String title;
    private String thumbnailUrl;
    private String m3u8Url;
    private String username;
    private LocalDateTime uploadTime;
    private Long viewCount;
    private Long likeCount;
}
