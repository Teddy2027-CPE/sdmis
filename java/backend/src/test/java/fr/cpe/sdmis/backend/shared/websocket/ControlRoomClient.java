package fr.cpe.sdmis.backend.shared.websocket;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

public final class ControlRoomClient extends StompSessionHandlerAdapter {

    private static final int TIMEOUT_IN_SECONDS = 5;
    private static final String PROBE = "probe";

    private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
    private final CompletableFuture<Throwable> refusal = new CompletableFuture<>();
    private final StompSession session;

    private ControlRoomClient(int port, String origin, StompHeaders connectHeaders) throws Exception {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        WebSocketHttpHeaders handshakeHeaders = new WebSocketHttpHeaders();
        handshakeHeaders.setOrigin(origin);
        this.session = stompClient
                .connectAsync(
                        "ws://127.0.0.1:%d%s".formatted(port, WebSocketConfiguration.CONTROL_ROOM_PATH),
                        handshakeHeaders,
                        connectHeaders,
                        this)
                .get(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
    }

    public static ControlRoomClient connect(int port, String token) throws Exception {
        return connect(port, token, "http://localhost:4200");
    }

    static ControlRoomClient connect(int port, String token, String origin) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        if (token != null) {
            connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return new ControlRoomClient(port, origin, connectHeaders);
    }

    void subscribe(String topic) {
        session.subscribe(topic, this);
    }

    void send(String destination) {
        session.send(destination, "{}".getBytes(StandardCharsets.UTF_8));
    }

    public void subscribeAndWait(String topic, SimpMessagingTemplate messagingTemplate) throws InterruptedException {
        subscribe(topic);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_IN_SECONDS);
        do {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("No message received on " + topic);
            }
            messagingTemplate.convertAndSend(topic, PROBE);
        } while (messages.poll(100, TimeUnit.MILLISECONDS) == null);
    }

    public String nextMessage() throws InterruptedException {
        String message;
        do {
            message = messages.poll(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
        } while (PROBE.equals(message));
        return message;
    }

    Throwable refusal() throws Exception {
        return refusal.get(TIMEOUT_IN_SECONDS, TimeUnit.SECONDS);
    }

    public void disconnect() {
        if (session.isConnected()) {
            session.disconnect();
        }
    }

    @Override
    public Type getPayloadType(StompHeaders headers) {
        return byte[].class;
    }

    @Override
    public void handleFrame(StompHeaders headers, Object payload) {
        if (payload instanceof byte[] content) {
            messages.add(new String(content, StandardCharsets.UTF_8));
        }
    }

    @Override
    public void handleException(
            StompSession stompSession, StompCommand command, StompHeaders headers, byte[] payload, Throwable failure) {
        refusal.complete(failure);
    }

    @Override
    public void handleTransportError(StompSession stompSession, Throwable failure) {
        refusal.complete(failure);
    }
}
