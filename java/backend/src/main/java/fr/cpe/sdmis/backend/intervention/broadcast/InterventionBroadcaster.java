package fr.cpe.sdmis.backend.intervention.broadcast;

import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.shared.websocket.WebSocketConfiguration;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class InterventionBroadcaster {

    private static final String INTERVENTIONS_TOPIC = WebSocketConfiguration.TOPIC_PREFIX + "/interventions";

    private final SimpMessagingTemplate messagingTemplate;

    InterventionBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener
    void broadcast(InterventionChanged event) {
        messagingTemplate.convertAndSend(INTERVENTIONS_TOPIC, InterventionChangedMessage.from(event));
    }
}
