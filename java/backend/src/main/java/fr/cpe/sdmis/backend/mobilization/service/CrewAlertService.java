package fr.cpe.sdmis.backend.mobilization.service;

import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.mobilization.model.AlertSent;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class CrewAlertService {

    private static final Duration RESPONSE_TIME = Duration.ofMinutes(2);

    private final AlertRepository alertRepository;
    private final FirefighterRepository firefighterRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;

    CrewAlertService(
            AlertRepository alertRepository,
            FirefighterRepository firefighterRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher) {
        this.alertRepository = alertRepository;
        this.firefighterRepository = firefighterRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
    }

    public void alertMissingFirefighters(VehicleCrew crew, Instant now) {
        int missingFirefighterCount = crew.missingFirefighterCount();
        if (missingFirefighterCount == 0) {
            return;
        }
        List<Long> firefighterIds = alertRepository.findAndLockNextFirefighters(crew, missingFirefighterCount);
        for (long firefighterId : firefighterIds) {
            long alertId = alertRepository.send(crew, firefighterId, now, now.plus(RESPONSE_TIME));
            firefighterRepository.changeStatus(firefighterId, FirefighterStatus.ALERTED, now);
            record(crew, IncidentEventType.ALERT_SENT, firefighterId, now);
            eventPublisher.publishEvent(new AlertSent(alertId, firefighterId));
        }
        if (firefighterIds.size() < missingFirefighterCount) {
            incidentJournal.record(event(crew, IncidentEventType.NO_FIREFIGHTER_AVAILABLE, now));
        }
    }

    public void record(VehicleCrew crew, IncidentEventType type, long firefighterId, Instant now) {
        incidentJournal.record(event(crew, type, now).concerning(firefighterId));
    }

    public void record(VehicleCrew crew, IncidentEventType type, Instant now) {
        incidentJournal.record(event(crew, type, now));
    }

    public void recordDecision(VehicleCrew crew, IncidentEventType type, long operatorId, Instant now) {
        incidentJournal.record(event(crew, type, now).decidedBy(operatorId));
    }

    public void announceChange(VehicleCrew crew) {
        eventPublisher.publishEvent(new InterventionChanged(crew.interventionId(), crew.incidentId()));
    }

    private static IncidentEvent event(VehicleCrew crew, IncidentEventType type, Instant now) {
        return IncidentEvent.ofIntervention(
                        crew.incidentId(), crew.interventionId(), type, now, Map.of("vehicle", crew.vehicleName()))
                .about(crew.vehicleId());
    }
}
