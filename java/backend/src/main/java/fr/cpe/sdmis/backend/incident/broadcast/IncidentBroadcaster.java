package fr.cpe.sdmis.backend.incident.broadcast;

import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.shared.websocket.WebSocketConfiguration;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class IncidentBroadcaster {

    private static final String INCIDENTS_TOPIC = WebSocketConfiguration.TOPIC_PREFIX + "/incidents";

    private final SimpMessagingTemplate messagingTemplate;

    IncidentBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener
    void broadcast(IncidentChanged event) {
        messagingTemplate.convertAndSend(INCIDENTS_TOPIC, IncidentChangedMessage.from(event));
    }
}
