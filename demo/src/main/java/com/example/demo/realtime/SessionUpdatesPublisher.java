package com.example.demo.realtime;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sau khi commit: đẩy {@link SessionChangedEvent} qua Redis pub/sub để MỌI instance BE
 * (nếu sau này chạy nhiều instance) cùng báo cho các màn đang mở WebSocket của mình.
 * Chạy 1 instance thì vẫn đi qua Redis, không cần cấu hình gì thêm.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionUpdatesPublisher {

    private static final String TOPIC = "realtime:session-changed";

    private final RedissonClient redissonClient;
    private final SessionUpdatesHandler handler;
    private final JsonMapper jsonMapper;

    private RTopic topic;
    private int listenerId = -1;

    @PostConstruct
    void subscribe() {
        topic = redissonClient.getTopic(TOPIC);
        listenerId = topic.addListener(String.class, (channel, json) -> {
            try {
                handler.broadcast(jsonMapper.readValue(json, SessionChangedEvent.class));
            } catch (RuntimeException e) {
                log.warn("Không đọc được tin realtime: {}", e.getMessage());
            }
        });
    }

    @PreDestroy
    void unsubscribe() {
        if (topic != null && listenerId >= 0) {
            topic.removeListener(listenerId);
        }
    }

    /** Chỉ chạy khi transaction đã commit → màn hình tải lại sẽ đọc được dữ liệu mới. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSessionChanged(SessionChangedEvent event) {
        try {
            topic.publish(jsonMapper.writeValueAsString(event));
        } catch (RuntimeException e) {
            // Realtime chỉ là tiện ích: lỗi Redis không được làm hỏng nghiệp vụ đã commit.
            // Màn hình vẫn tự tải lại định kỳ.
            log.warn("Không đẩy được tin realtime cho phiên {}: {}", event.sessionId(), e.getMessage());
        }
    }
}
