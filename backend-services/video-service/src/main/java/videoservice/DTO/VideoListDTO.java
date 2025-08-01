package videoservice.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class VideoListDTO {
    private Long id;
    private String title;
    private String thumbnailUrl;
    private String m3u8Url;
    private String status;
    private String uploadTime;
    private int progress;
}
