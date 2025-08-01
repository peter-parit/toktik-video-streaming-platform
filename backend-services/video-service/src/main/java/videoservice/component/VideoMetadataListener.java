package videoservice.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;
import videoservice.DTO.VideoMetadataDTO;
import videoservice.service.VideoService;

@Component
public class VideoMetadataListener implements MessageListener {

    private final ObjectMapper objectMapper;
    private final VideoService videoService;

    public VideoMetadataListener(ObjectMapper objectMapper, VideoService videoService) {
        this.objectMapper = objectMapper;
        this.videoService = videoService;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String messageBody = new String(message.getBody());
            VideoMetadataDTO metadata = objectMapper.readValue(messageBody, VideoMetadataDTO.class);
            videoService.updateMetadata(metadata);
            System.out.println("Received metadata: " + metadata);
        } catch (Exception e) {
            System.err.println("Error processing Redis message: " + e.getMessage());
        }
    }
}