package fr.cpe.sdmis.backend.radio.gateway;

import fr.cpe.sdmis.backend.radio.model.AcknowledgementReady;
import fr.cpe.sdmis.backend.radio.model.FrameObsolete;
import fr.cpe.sdmis.backend.radio.model.FrameReady;
import fr.cpe.sdmis.backend.radio.usecase.ListFramesToResendUseCase;
import fr.cpe.sdmis.backend.radio.usecase.MarkFrameSentUseCase;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.TextMessage;
import tools.jackson.databind.json.JsonMapper;

@Component
class GatewayDownlink {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayDownlink.class);

    private final GatewayConnection gatewayConnection;
    private final ListFramesToResendUseCase listFramesToResendUseCase;
    private final MarkFrameSentUseCase markFrameSentUseCase;
    private final JsonMapper jsonMapper;
    private final ExecutorService orderedExecutor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("gateway-downlink").factory());

    GatewayDownlink(
            GatewayConnection gatewayConnection,
            ListFramesToResendUseCase listFramesToResendUseCase,
            MarkFrameSentUseCase markFrameSentUseCase,
            JsonMapper jsonMapper) {
        this.gatewayConnection = gatewayConnection;
        this.listFramesToResendUseCase = listFramesToResendUseCase;
        this.markFrameSentUseCase = markFrameSentUseCase;
        this.jsonMapper = jsonMapper;
    }

    @TransactionalEventListener
    void send(FrameReady frame) {
        inOrder(() -> sendOrder(frame));
    }

    @TransactionalEventListener
    void send(AcknowledgementReady acknowledgement) {
        inOrder(() -> send(SendCommand.ofAcknowledgement(acknowledgement.content())));
    }

    @TransactionalEventListener
    void stop(FrameObsolete frame) {
        inOrder(() -> send(new StopCommand(frame.id())));
    }

    void resendUnansweredOrders() {
        inOrder(() -> listFramesToResendUseCase.execute().forEach(this::sendOrder));
    }

    @PreDestroy
    void close() {
        orderedExecutor.close();
    }

    private void sendOrder(FrameReady frame) {
        if (send(SendCommand.ofOrder(frame.id(), frame.content()))) {
            markFrameSentUseCase.execute(frame.id());
        }
    }

    private boolean send(Record command) {
        return gatewayConnection.send(new TextMessage(jsonMapper.writeValueAsString(command)));
    }

    private void inOrder(Runnable task) {
        orderedExecutor.execute(() -> {
            try {
                task.run();
            } catch (RuntimeException exception) {
                LOGGER.error("Downlink to the gateway failed", exception);
            }
        });
    }
}
