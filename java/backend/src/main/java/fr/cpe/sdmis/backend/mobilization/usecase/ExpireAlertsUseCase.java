package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.mobilization.model.Alert;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExpireAlertsUseCase {

    private final InterventionRepository interventionRepository;
    private final AlertRepository alertRepository;
    private final CrewRepository crewRepository;
    private final FirefighterRepository firefighterRepository;
    private final CrewAlertService crewAlertService;
    private final Clock clock;

    ExpireAlertsUseCase(
            InterventionRepository interventionRepository,
            AlertRepository alertRepository,
            CrewRepository crewRepository,
            FirefighterRepository firefighterRepository,
            CrewAlertService crewAlertService,
            Clock clock) {
        this.interventionRepository = interventionRepository;
        this.alertRepository = alertRepository;
        this.crewRepository = crewRepository;
        this.firefighterRepository = firefighterRepository;
        this.crewAlertService = crewAlertService;
        this.clock = clock;
    }

    @Transactional
    public void execute() {
        Instant now = clock.instant();
        for (long interventionId : alertRepository.findInterventionsWithOverdueAlerts(now)) {
            interventionRepository.lockIfExists(interventionId);
            List<Alert> expiredAlerts = alertRepository.expireOverdue(interventionId, now);
            expiredAlerts.forEach(alert ->
                    firefighterRepository.changeStatus(alert.firefighterId(), FirefighterStatus.AVAILABLE, now));
            expiredAlerts.stream()
                    .map(Alert::assignmentId)
                    .distinct()
                    .forEach(assignmentId -> alertNextFirefighters(assignmentId, expiredAlerts, now));
        }
    }

    private void alertNextFirefighters(long assignmentId, List<Alert> expiredAlerts, Instant now) {
        crewRepository.findActive(assignmentId).ifPresent(crew -> {
            expiredAlerts.stream()
                    .filter(alert -> alert.assignmentId() == assignmentId)
                    .forEach(alert ->
                            crewAlertService.record(crew, IncidentEventType.ALERT_EXPIRED, alert.firefighterId(), now));
            crewAlertService.alertMissingFirefighters(crew, now);
            crewAlertService.announceChange(crew);
        });
    }
}
