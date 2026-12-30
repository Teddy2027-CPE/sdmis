package fr.cpe.sdmis.backend.radio.service;

import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.radio.model.AcknowledgementReady;
import fr.cpe.sdmis.backend.radio.model.FrameObsolete;
import fr.cpe.sdmis.backend.radio.model.FrameReady;
import fr.cpe.sdmis.backend.radio.model.OrderRecipient;
import fr.cpe.sdmis.backend.radio.model.RadioVehicle;
import fr.cpe.sdmis.backend.radio.model.VehicleOrder;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameData;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class VehicleOrderService {

    private static final Duration ANSWER_DELAY = Duration.ofSeconds(15);

    private final SentFrameRepository sentFrameRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final FrameEncoder frameEncoder = new FrameEncoder();

    VehicleOrderService(
            SentFrameRepository sentFrameRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.sentFrameRepository = sentFrameRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public void send(OrderRecipient recipient, FrameData order) {
        Frame frame =
                new Frame(recipient.radioId(), sentFrameRepository.takeNextSequence(recipient.vehicleId()), order);
        byte[] content = frameEncoder.encode(frame);
        long frameId = sentFrameRepository.save(
                recipient, frame, content, clock.instant().plus(ANSWER_DELAY));
        eventPublisher.publishEvent(new FrameReady(frameId, content));
    }

    public void acknowledgeFrameOf(RadioVehicle vehicle, int receivedSequence) {
        Frame acknowledgement = new Frame(
                vehicle.radioId(), sentFrameRepository.takeNextSequence(vehicle.id()), new AckData(receivedSequence));
        eventPublisher.publishEvent(new AcknowledgementReady(frameEncoder.encode(acknowledgement)));
    }

    public void receiveAcknowledgement(VehicleOrder order) {
        Instant now = clock.instant();
        if (sentFrameRepository.acknowledge(order, now)) {
            report(order, order.type().acknowledgedEventType(), now);
            eventPublisher.publishEvent(new FrameObsolete(order.id()));
        }
    }

    public void failIfUnanswered(VehicleOrder order) {
        if (sentFrameRepository.failIfUnanswered(order.id())) {
            report(order, order.type().failedEventType(), clock.instant());
        }
    }

    private void report(VehicleOrder order, IncidentEventType eventType, Instant now) {
        incidentJournal.record(
                IncidentEvent.ofIntervention(order.incidentId(), order.interventionId(), eventType, now, Map.of())
                        .about(order.vehicleId()));
        eventPublisher.publishEvent(new InterventionChanged(order.interventionId(), order.incidentId()));
    }
}
