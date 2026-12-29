package fr.cpe.sdmis.decision.proposal.usecase;

import fr.cpe.sdmis.decision.proposal.model.Proposal;
import fr.cpe.sdmis.decision.proposal.model.ReportedIncident;
import fr.cpe.sdmis.decision.proposal.model.VehicleSelection;
import fr.cpe.sdmis.decision.proposal.repository.IncidentRepository;
import fr.cpe.sdmis.decision.proposal.repository.ProposalRepository;
import fr.cpe.sdmis.decision.proposal.repository.VehicleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProposeVehiclesUseCase {

    private final IncidentRepository incidentRepository;
    private final VehicleRepository vehicleRepository;
    private final ProposalRepository proposalRepository;

    ProposeVehiclesUseCase(
            IncidentRepository incidentRepository,
            VehicleRepository vehicleRepository,
            ProposalRepository proposalRepository) {
        this.incidentRepository = incidentRepository;
        this.vehicleRepository = vehicleRepository;
        this.proposalRepository = proposalRepository;
    }

    @Transactional
    public void execute(long incidentId) {
        incidentRepository.findReported(incidentId).ifPresent(this::propose);
    }

    private void propose(ReportedIncident incident) {
        Proposal proposal = VehicleSelection.select(
                incident.requiredVehicles(), vehicleRepository.findAvailableAround(incident.id()));
        if (incidentRepository.markAwaitingValidation(incident)) {
            proposalRepository.saveAndNotify(incident.id(), proposal);
        }
    }
}
