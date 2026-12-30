package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.mobilization.model.Alert;
import fr.cpe.sdmis.backend.mobilization.model.AlertAlreadyHandledException;
import fr.cpe.sdmis.backend.mobilization.model.AlertExpiredException;
import fr.cpe.sdmis.backend.mobilization.model.AlertNotFoundException;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RespondToAlertUseCase {

    private final FirefighterRepository firefighterRepository;
    private final InterventionRepository interventionRepository;
    private final AlertRepository alertRepository;
    private final CrewRepository crewRepository;
    private final CrewAlertService crewAlertService;
    private final Clock clock;

    RespondToAlertUseCase(
            FirefighterRepository firefighterRepository,
            InterventionRepository interventionRepository,
            AlertRepository alertRepository,
            CrewRepository crewRepository,
            CrewAlertService crewAlertService,
            Clock clock) {
        this.firefighterRepository = firefighterRepository;
        this.interventionRepository = interventionRepository;
        this.alertRepository = alertRepository;
        this.crewRepository = crewRepository;
        this.crewAlertService = crewAlertService;
        this.clock = clock;
    }

    @Transactional
    public ReceivedAlert execute(String keycloakSubject, long alertId, boolean accepted) {
        Firefighter firefighter = firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        Alert alert = lockPendingAlert(firefighter.id(), alertId);
        VehicleCrew crew =
                crewRepository.findActive(alert.assignmentId()).orElseThrow(AlertAlreadyHandledException::new);
        Instant now = clock.instant();
        if (accepted) {
            accept(alert, crew, now);
        } else {
            decline(alert, crew, now);
        }
        crewAlertService.announceChange(crew);
        return alertRepository.findReceived(firefighter.id(), alertId).orElseThrow(AlertNotFoundException::new);
    }

    private Alert lockPendingAlert(long firefighterId, long alertId) {
        long interventionId = alertRepository
                .findOwnedBy(firefighterId, alertId)
                .orElseThrow(AlertNotFoundException::new)
                .interventionId();
        interventionRepository.lockIfExists(interventionId);
        Alert alert = alertRepository.findOwnedBy(firefighterId, alertId).orElseThrow(AlertNotFoundException::new);
        if (alert.isExpiredAt(clock.instant())) {
            throw new AlertExpiredException();
        }
        if (alert.status() != AlertStatus.SENT) {
            throw new AlertAlreadyHandledException();
        }
        return alert;
    }

    private void accept(Alert alert, VehicleCrew crew, Instant now) {
        alertRepository.changeStatus(alert.id(), AlertStatus.ACCEPTED, now);
        firefighterRepository.changeStatus(alert.firefighterId(), FirefighterStatus.MOBILIZED, now);
        crewRepository.addAlerted(alert.id(), alert.firefighterId(), now);
        crewAlertService.record(crew, IncidentEventType.ALERT_ACCEPTED, alert.firefighterId(), now);
        boolean minimumJustReached = crewRepository
                .findActive(crew.assignmentId())
                .filter(updatedCrew -> !updatedCrew.complete() && updatedCrew.hasReachedItsMinimum())
                .isPresent();
        if (minimumJustReached) {
            crewRepository.markComplete(crew.assignmentId(), now);
            crewAlertService.record(crew, IncidentEventType.CREW_COMPLETE, now);
        }
    }

    private void decline(Alert alert, VehicleCrew crew, Instant now) {
        alertRepository.changeStatus(alert.id(), AlertStatus.DECLINED, now);
        firefighterRepository.changeStatus(alert.firefighterId(), FirefighterStatus.AVAILABLE, now);
        crewAlertService.record(crew, IncidentEventType.ALERT_DECLINED, alert.firefighterId(), now);
        crewRepository
                .findActive(crew.assignmentId())
                .ifPresent(updatedCrew -> crewAlertService.alertMissingFirefighters(updatedCrew, now));
    }
}
