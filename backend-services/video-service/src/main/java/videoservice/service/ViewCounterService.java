package videoservice.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import videoservice.DTO.ViewEvent;
import videoservice.Video;
import videoservice.repository.VideoRepository;

import java.time.Duration;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ViewCounterService {

    private final RedisTemplate<String, Object> redisTemplate;

    private VideoRepository videoRepository;

    private static final String VIEW_QUEUE_KEY = "view_events";
    private static final String VIEW_COUNT_CACHE_KEY = "video:views:";

    public void queueViewEvent(Long videoId) {
        ViewEvent event = ViewEvent.builder()
                .videoId(videoId)
                .timestamp(System.currentTimeMillis())
                .build();

        redisTemplate.opsForList().leftPush(VIEW_QUEUE_KEY, event);
        redisTemplate.opsForValue().increment(VIEW_COUNT_CACHE_KEY + videoId, 1);
    }

    public Long getCurrentViewCount(Long videoId) {
        String cacheKey = VIEW_COUNT_CACHE_KEY + videoId;

        Object cached = redisTemplate.opsForValue().get(cacheKey);
        Long cachedCount = (cached instanceof Number) ? ((Number) cached).longValue() : null;

        if (cachedCount != null) {
            return cachedCount;
        }

        Video video = videoRepository.getVideoById(videoId);
        Long dbCount = video.getViewCount();
        redisTemplate.opsForValue().set(cacheKey, dbCount, Duration.ofMinutes(10));
        return dbCount;
    }

    @PostConstruct
    public void initializeViewCounts() {
        System.out.println("Initializing view counts");
        List<Video> allVideos = videoRepository.getAllProcessedVideos();
        for (Video video : allVideos) {
            String cacheKey = VIEW_COUNT_CACHE_KEY + video.getId();
            redisTemplate.opsForValue().set(cacheKey, video.getViewCount(), Duration.ofMinutes(20));
        }
    }

    @Autowired
    public void setVideoRepository(VideoRepository videoRepository) {
        this.videoRepository = videoRepository;
    }
}
