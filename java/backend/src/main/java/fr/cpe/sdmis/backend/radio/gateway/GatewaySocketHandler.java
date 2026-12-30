package fr.cpe.sdmis.backend.radio.gateway;

import fr.cpe.sdmis.backend.radio.usecase.RecordEmissionResultUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
class GatewaySocketHandler extends TextWebSocketHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewaySocketHandler.class);

    private final GatewayConnection gatewayConnection;
    private final GatewayDownlink gatewayDownlink;
    private final RecordEmissionResultUseCase recordEmissionResultUseCase;
    private final JsonMapper jsonMapper;

    GatewaySocketHandler(
            GatewayConnection gatewayConnection,
            GatewayDownlink gatewayDownlink,
            RecordEmissionResultUseCase recordEmissionResultUseCase,
            JsonMapper jsonMapper) {
        this.gatewayConnection = gatewayConnection;
        this.gatewayDownlink = gatewayDownlink;
        this.recordEmissionResultUseCase = recordEmissionResultUseCase;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        gatewayConnection.open(session);
        gatewayDownlink.resendUnansweredOrders();
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            GatewayReport report = jsonMapper.readValue(message.getPayload(), GatewayReport.class);
            if (report != null && report.isResult()) {
                recordEmissionResultUseCase.execute(report.id(), report.emissionCount(), report.isAbandoned());
            } else {
                LOGGER.info("Gateway message ignored");
            }
        } catch (JacksonException exception) {
            LOGGER.warn("Unreadable gateway message ignored", exception);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        gatewayConnection.forget(session);
    }
}
