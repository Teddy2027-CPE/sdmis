package fr.cpe.sdmis.backend.radio.gateway;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

@Component
class GatewayConnection {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayConnection.class);
    private static final CloseStatus REPLACED = new CloseStatus(4000, "Replaced by a new connection");
    private static final int SEND_TIME_LIMIT_IN_MILLISECONDS = 5_000;
    private static final int BUFFER_SIZE_LIMIT_IN_BYTES = 64 * 1024;

    private final AtomicReference<WebSocketSession> currentSession = new AtomicReference<>();

    void open(WebSocketSession session) {
        WebSocketSession previousSession = currentSession.getAndSet(new ConcurrentWebSocketSessionDecorator(
                session, SEND_TIME_LIMIT_IN_MILLISECONDS, BUFFER_SIZE_LIMIT_IN_BYTES));
        LOGGER.info("Gateway connected");
        if (previousSession != null) {
            close(previousSession);
        }
    }

    void forget(WebSocketSession session) {
        WebSocketSession openSession = currentSession.get();
        if (openSession != null
                && openSession.getId().equals(session.getId())
                && currentSession.compareAndSet(openSession, null)) {
            LOGGER.warn("Gateway disconnected");
        }
    }

    boolean send(WebSocketMessage<?> message) {
        WebSocketSession session = currentSession.get();
        if (session == null) {
            return false;
        }
        try {
            session.sendMessage(message);
            return true;
        } catch (IOException | IllegalStateException exception) {
            LOGGER.warn("Message not sent to the gateway", exception);
            return false;
        }
    }

    @Scheduled(fixedRate = 30, timeUnit = TimeUnit.SECONDS)
    void ping() {
        send(new PingMessage());
    }

    private static void close(WebSocketSession session) {
        try {
            session.close(REPLACED);
        } catch (IOException exception) {
            LOGGER.debug("Previous gateway session already closed", exception);
        }
    }
}
