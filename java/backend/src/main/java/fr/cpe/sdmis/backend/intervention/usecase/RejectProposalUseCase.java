package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.model.InterventionNotFoundException;
import fr.cpe.sdmis.backend.intervention.model.ProposalAlreadyHandledException;
import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RejectProposalUseCase {

    private final AccountRepository accountRepository;
    private final InterventionRepository interventionRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    RejectProposalUseCase(
            AccountRepository accountRepository,
            InterventionRepository interventionRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.interventionRepository = interventionRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void execute(long interventionId, int expectedVersion, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        if (!interventionRepository.lockIfExists(interventionId)) {
            throw new InterventionNotFoundException();
        }
        ProposedIntervention proposal = interventionRepository
                .findProposed(interventionId)
                .filter(proposed -> proposed.version() == expectedVersion)
                .orElseThrow(ProposalAlreadyHandledException::new);
        interventionRepository.reject(interventionId);
        incidentJournal.record(IncidentEvent.ofIntervention(
                        proposal.incidentId(),
                        interventionId,
                        IncidentEventType.INTERVENTION_REJECTED,
                        clock.instant(),
                        Map.of())
                .decidedBy(operatorId));
        eventPublisher.publishEvent(new InterventionChanged(interventionId, proposal.incidentId()));
        eventPublisher.publishEvent(new IncidentChanged(proposal.incidentId()));
    }
}
