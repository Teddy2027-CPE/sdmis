package fr.cpe.sdmis.backend.shared.websocket;

import fr.cpe.sdmis.backend.shared.security.WebProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfiguration implements WebSocketMessageBrokerConfigurer {

    public static final String CONTROL_ROOM_PATH = "/ws/control-room";
    public static final String GATEWAY_PATH = "/ws/gateway";
    public static final String TOPIC_PREFIX = "/topic";

    private static final long[] HEARTBEAT_IN_MILLISECONDS = {10_000, 10_000};

    private final WebProperties webProperties;
    private final StompAccessInterceptor stompAccessInterceptor;

    WebSocketConfiguration(WebProperties webProperties, StompAccessInterceptor stompAccessInterceptor) {
        this.webProperties = webProperties;
        this.stompAccessInterceptor = stompAccessInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(CONTROL_ROOM_PATH)
                .setAllowedOrigins(webProperties.allowedOrigins().toArray(String[]::new));
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        SimpleAsyncTaskScheduler heartbeatScheduler = new SimpleAsyncTaskScheduler();
        heartbeatScheduler.setThreadNamePrefix("websocket-heartbeat-");
        registry.enableSimpleBroker(TOPIC_PREFIX)
                .setHeartbeatValue(HEARTBEAT_IN_MILLISECONDS)
                .setTaskScheduler(heartbeatScheduler);
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(stompAccessInterceptor);
    }
}
