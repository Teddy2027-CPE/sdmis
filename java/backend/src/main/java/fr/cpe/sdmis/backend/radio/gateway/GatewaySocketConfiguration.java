package fr.cpe.sdmis.backend.radio.gateway;

import fr.cpe.sdmis.backend.shared.websocket.WebSocketConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableScheduling
@EnableWebSocket
class GatewaySocketConfiguration implements WebSocketConfigurer {

    private final GatewaySocketHandler gatewaySocketHandler;

    GatewaySocketConfiguration(GatewaySocketHandler gatewaySocketHandler) {
        this.gatewaySocketHandler = gatewaySocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(gatewaySocketHandler, WebSocketConfiguration.GATEWAY_PATH);
    }
}
