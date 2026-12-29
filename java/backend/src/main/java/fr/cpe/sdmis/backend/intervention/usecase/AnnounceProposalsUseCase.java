package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AnnounceProposalsUseCase {

    private final InterventionRepository interventionRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    AnnounceProposalsUseCase(
            InterventionRepository interventionRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.interventionRepository = interventionRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void execute() {
        interventionRepository.findProposedWithoutAnnouncement().forEach(this::announce);
    }

    private void announce(ProposedIntervention proposal) {
        record(proposal, IncidentEventType.PROPOSAL_COMPUTED, Map.of("vehicles", proposal.vehicles()));
        if (!proposal.missingVehicles().isEmpty()) {
            record(
                    proposal,
                    IncidentEventType.PROPOSAL_INCOMPLETE,
                    Map.of("missingVehicles", proposal.missingVehicles()));
        }
        eventPublisher.publishEvent(new InterventionChanged(proposal.id(), proposal.incidentId()));
        eventPublisher.publishEvent(new IncidentChanged(proposal.incidentId()));
    }

    private void record(ProposedIntervention proposal, IncidentEventType type, Map<String, Object> details) {
        incidentJournal.record(
                IncidentEvent.ofIntervention(proposal.incidentId(), proposal.id(), type, clock.instant(), details));
    }
}
