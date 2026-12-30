package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentChangedException;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CancelIncidentUseCase {

    private final AccountRepository accountRepository;
    private final IncidentRepository incidentRepository;
    private final InterventionRepository interventionRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    CancelIncidentUseCase(
            AccountRepository accountRepository,
            IncidentRepository incidentRepository,
            InterventionRepository interventionRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.incidentRepository = incidentRepository;
        this.interventionRepository = interventionRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void execute(long incidentId, int expectedVersion, String reason, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        if (incidentRepository.findById(incidentId).isEmpty()) {
            throw new IncidentNotFoundException();
        }
        Instant now = clock.instant();
        Optional<Long> cancelledProposalId = interventionRepository.cancelProposalOf(incidentId, now);
        if (!incidentRepository.cancel(incidentId, expectedVersion, reason)) {
            throw new IncidentChangedException();
        }
        cancelledProposalId.ifPresent(proposalId -> {
            incidentJournal.record(IncidentEvent.ofIntervention(
                            incidentId, proposalId, IncidentEventType.PROPOSAL_CANCELLED, now, Map.of())
                    .decidedBy(operatorId));
            eventPublisher.publishEvent(new InterventionChanged(proposalId, incidentId));
        });
        incidentJournal.record(IncidentEvent.ofIncident(incidentId, IncidentEventType.INCIDENT_CANCELLED, now, Map.of())
                .decidedBy(operatorId));
        eventPublisher.publishEvent(new IncidentChanged(incidentId));
    }
}
