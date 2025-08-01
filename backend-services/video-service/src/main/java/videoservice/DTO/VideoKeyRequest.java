package videoservice.DTO;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VideoKeyRequest {
    @JsonProperty("video_key")
    private String videoKey;
    @JsonProperty("videoId")
    private Long videoId;
    public VideoKeyRequest(String videoKey, Long videoId) {
        this.videoKey = videoKey;
        this.videoId = videoId;
    }
}
