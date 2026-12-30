package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.mobilization.model.CrewChangedException;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ResendAlertsUseCase {

    private final AccountRepository accountRepository;
    private final InterventionRepository interventionRepository;
    private final CrewRepository crewRepository;
    private final CrewAlertService crewAlertService;
    private final Clock clock;

    ResendAlertsUseCase(
            AccountRepository accountRepository,
            InterventionRepository interventionRepository,
            CrewRepository crewRepository,
            CrewAlertService crewAlertService,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.interventionRepository = interventionRepository;
        this.crewRepository = crewRepository;
        this.crewAlertService = crewAlertService;
        this.clock = clock;
    }

    @Transactional
    public void execute(long assignmentId, int displayedAlertRound, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        crewRepository
                .findActive(assignmentId)
                .ifPresent(crew -> interventionRepository.lockIfExists(crew.interventionId()));
        VehicleCrew crew = crewRepository
                .findActive(assignmentId)
                .filter(current -> current.missingFirefighterCount() > 0 && current.alertRound() == displayedAlertRound)
                .orElseThrow(CrewChangedException::new);
        Instant now = clock.instant();
        crewRepository.startNextAlertRound(assignmentId);
        crewAlertService.recordDecision(crew, IncidentEventType.ALERTS_RESENT, operatorId, now);
        crewRepository
                .findActive(assignmentId)
                .ifPresent(updatedCrew -> crewAlertService.alertMissingFirefighters(updatedCrew, now));
        crewAlertService.announceChange(crew);
    }
}
