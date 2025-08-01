package videoservice.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VideoMetadataDTO {
    private String objectKey;
    private String m3u8Key;
    private String thumbnailKey;
    private String convertedKey;
    private String status;
}