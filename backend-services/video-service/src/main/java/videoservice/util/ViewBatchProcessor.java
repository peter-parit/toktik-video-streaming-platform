package videoservice.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import videoservice.DTO.NotificationBody;
import videoservice.DTO.ViewEvent;
import videoservice.Video;
import videoservice.component.RedisMessagePublisher;
import videoservice.service.VideoService;

import java.time.Duration;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ViewBatchProcessor {

    private final RedisTemplate<String, Object> redisTemplate;
    private final VideoService videoService;
    private final RedisMessagePublisher redisMessagePublisher;

    private static final String VIEW_QUEUE_KEY = "view_events";
    private static final String VIEW_COUNT_CACHE_KEY = "video:views:";
    private static final String VIEW_BATCH_LOCK = "view_batch_processing";

    @Scheduled(fixedDelay = 30000)
    public void processBatch() {
        Boolean lockAcquired = redisTemplate.opsForValue()
                .setIfAbsent(VIEW_BATCH_LOCK, "locked", Duration.ofMinutes(1));

        if (Boolean.FALSE.equals(lockAcquired)) {
            return;
        }

        try {
            Map<Long, Integer> viewCounts = new HashMap<>();
            List<ViewEvent> events = new ArrayList<>();

            for (int i = 0; i < 1000; i++) {
                ViewEvent event = (ViewEvent) redisTemplate.opsForList()
                        .rightPop(VIEW_QUEUE_KEY);
                if (event == null) break;

                events.add(event);
                viewCounts.merge(event.getVideoId(), 1, Integer::sum);
            }

            if (!viewCounts.isEmpty()) {
                updateDatabase(viewCounts);

                for (Map.Entry<Long, Integer> entry : viewCounts.entrySet()) {
                    Long videoId = entry.getKey();

                    // get updated count from db
                    Video video = videoService.getVideoById(videoId);
                    Long finalCount = video.getViewCount();

                    // update cache
                    redisTemplate.opsForValue().set(
                            VIEW_COUNT_CACHE_KEY + videoId,
                            finalCount,
                            Duration.ofMinutes(10)
                    );

                    // Notify WebSocket clients with accurate count
                    redisMessagePublisher.publish(
                            NotificationBody.builder()
                                    .notificationType("view_update")
                                    .notificationId("" + UUID.randomUUID())
                                    .author(video.getUsername())
                                    .videoId(videoId)
                                    .value(finalCount)
                                    .build());
                }

                log.info("Processed {} view events for {} videos", events.size(), viewCounts.size());
            }

        } finally {
            redisTemplate.delete(VIEW_BATCH_LOCK);
        }
    }

    private void updateDatabase(Map<Long, Integer> viewCounts) {
        for (Map.Entry<Long, Integer> entry : viewCounts.entrySet()) {
            videoService.incrementViewCountBatch(entry.getKey(), entry.getValue());
        }
    }
}