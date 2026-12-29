package fr.cpe.sdmis.backend.vehicle.broadcast;

import fr.cpe.sdmis.backend.shared.websocket.WebSocketConfiguration;
import fr.cpe.sdmis.backend.vehicle.model.VehicleMoved;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class VehicleBroadcaster {

    private static final String VEHICLES_TOPIC = WebSocketConfiguration.TOPIC_PREFIX + "/vehicles";

    private final SimpMessagingTemplate messagingTemplate;

    VehicleBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener
    void broadcast(VehicleMoved event) {
        messagingTemplate.convertAndSend(VEHICLES_TOPIC, VehicleMovedMessage.from(event));
    }

    @TransactionalEventListener
    void broadcast(VehicleStatusChanged event) {
        messagingTemplate.convertAndSend(VEHICLES_TOPIC, VehicleStatusChangedMessage.from(event));
    }
}
