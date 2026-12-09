package com.example.demo.realtime;

import com.example.demo.security.PermissionJwtAuthenticationConverter;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * WebSocket /ws: màn chart (3 màn đầu line, màn data entry…) nhận tin "phiếu line X ngày Y ca Z vừa đổi"
 * để tự tải lại, không phải bấm tay.
 * <p>
 * Giao thức (JSON text):
 * <ol>
 *   <li>Client mở kết nối rồi gửi {@code {"type":"auth","token":"<access token>"}} trong 10 giây
 *       (trình duyệt không gắn được header Authorization cho WebSocket; không để token trên URL vì dễ lọt vào log).</li>
 *   <li>Token hợp lệ + còn phiên đăng nhập → server trả {@code {"type":"ready"}}; sai → đóng kết nối.</li>
 *   <li>Server đẩy {@code {"type":"session-changed","lineCode":..,"productionDate":..,"shift":..}}
 *       cho mọi màn đang mở (chart home ai đăng nhập cũng xem được).</li>
 *   <li>Client gửi {@code {"type":"ping"}} định kỳ để proxy không cắt kết nối rảnh; server trả {@code pong}.</li>
 * </ol>
 * Tin chỉ là tín hiệu (không chứa số liệu): client tự gọi lại API dashboard, nơi phân quyền được kiểm tra đầy đủ.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionUpdatesHandler extends TextWebSocketHandler {

    private static final long AUTH_TIMEOUT_SECONDS = 10;
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int SEND_BUFFER_BYTES = 64 * 1024;
    private static final CloseStatus UNAUTHORIZED = CloseStatus.POLICY_VIOLATION.withReason("unauthorized");

    private final JwtDecoder jwtDecoder;
    private final PermissionJwtAuthenticationConverter authenticationConverter;
    private final JsonMapper jsonMapper;

    /** Kết nối chưa gửi token. */
    private final Map<String, WebSocketSession> pending = new ConcurrentHashMap<>();
    /** Kết nối đã xác thực. */
    private final Map<String, Client> clients = new ConcurrentHashMap<>();
    private final ScheduledExecutorService authTimer = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ws-auth-timeout");
        thread.setDaemon(true);
        return thread;
    });

    private record Client(WebSocketSession session, String userCode) {
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // Decorator: nhiều thread (Redis listener, ping) cùng gửi vào 1 session an toàn.
        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_BYTES);
        pending.put(session.getId(), safe);
        authTimer.schedule(() -> {
            WebSocketSession stale = pending.remove(session.getId());
            if (stale != null) {
                close(stale, UNAUTHORIZED);
            }
        }, AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        JsonNode body;
        try {
            body = jsonMapper.readTree(message.getPayload());
        } catch (RuntimeException e) {
            close(session, CloseStatus.BAD_DATA);
            return;
        }
        String type = body.path("type").asString("");
        if ("auth".equals(type)) {
            authenticate(session.getId(), body.path("token").asString(""));
        } else if ("ping".equals(type)) {
            Client client = clients.get(session.getId());
            if (client != null) {
                send(client.session(), Map.of("type", "pong"));
            }
        }
    }

    private void authenticate(String sessionId, String token) {
        WebSocketSession session = pending.remove(sessionId);
        if (session == null) {
            return; // đã xác thực rồi, hoặc đã bị đóng vì quá hạn
        }
        try {
            Jwt jwt = jwtDecoder.decode(token);
            // Cùng kiểm tra như API: còn phiên đăng nhập (sid), tài khoản còn hoạt động. Không cần quyền riêng.
            AbstractAuthenticationToken auth = authenticationConverter.convert(jwt);
            clients.put(sessionId, new Client(session, auth.getName()));
            send(session, Map.of("type", "ready"));
        } catch (RuntimeException e) {
            close(session, UNAUTHORIZED);
        }
    }

    /** Báo cho mọi màn đang mở; gọi từ listener Redis (mọi instance). */
    public void broadcast(SessionChangedEvent event) {
        Map<String, Object> message = Map.of(
                "type", "session-changed",
                "lineCode", event.lineCode().name(),
                "productionDate", event.productionDate().toString(),
                "shift", event.shift().name());
        for (Client client : clients.values()) {
            send(client.session(), message);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        pending.remove(session.getId());
        clients.remove(session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        pending.remove(session.getId());
        clients.remove(session.getId());
    }

    @PreDestroy
    void shutdown() {
        authTimer.shutdownNow();
    }

    private void send(WebSocketSession session, Map<String, Object> message) {
        if (!session.isOpen()) {
            return;
        }
        try {
            session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(message)));
        } catch (IOException | RuntimeException e) {
            // Client chậm / mất mạng: bỏ kết nối, client sẽ tự kết nối lại.
            log.debug("Gửi WebSocket thất bại ({}): {}", session.getId(), e.getMessage());
            clients.remove(session.getId());
            close(session, CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    private static void close(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (IOException ignored) {
            // đã đóng
        }
    }
}
