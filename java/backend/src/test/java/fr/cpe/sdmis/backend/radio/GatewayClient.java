package fr.cpe.sdmis.backend.radio;

import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpHeaders;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

final class GatewayClient extends TextWebSocketHandler {

    private static final int TIMEOUT_IN_SECONDS = 5;

    private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
    private final CompletableFuture<CloseStatus> closeStatus = new CompletableFuture<>();
    private final WebSocketSession session;

    GatewayClient(int port, String token) throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        if (token != null) {
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        this.session = new StandardWebSocketClient()
                .execute(this, headers, URI.create("ws://127.0.0.1:%d/ws/gateway".formatted(port)))
                .get(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
    }

    String nextMessage() throws InterruptedException {
        return messages.poll(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
    }

    void send(String message) throws Exception {
        session.sendMessage(new TextMessage(message));
    }

    void close() throws Exception {
        session.close();
    }

    CloseStatus closeStatus() throws Exception {
        return closeStatus.get(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    protected void handleTextMessage(WebSocketSession webSocketSession, TextMessage message) {
        messages.add(message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession webSocketSession, CloseStatus status) {
        closeStatus.complete(status);
    }
}
