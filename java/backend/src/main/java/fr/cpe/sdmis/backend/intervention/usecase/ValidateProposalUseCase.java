package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.DispatchableVehicle;
import fr.cpe.sdmis.backend.intervention.model.InterventionNotFoundException;
import fr.cpe.sdmis.backend.intervention.model.ProposalAlreadyHandledException;
import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import fr.cpe.sdmis.backend.intervention.model.ProposedVehicle;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.intervention.service.VehicleDispatchService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ValidateProposalUseCase {

    private final AccountRepository accountRepository;
    private final InterventionRepository interventionRepository;
    private final DispatchableVehicleRepository dispatchableVehicleRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentJournal incidentJournal;
    private final VehicleDispatchService vehicleDispatchService;
    private final Clock clock;

    ValidateProposalUseCase(
            AccountRepository accountRepository,
            InterventionRepository interventionRepository,
            DispatchableVehicleRepository dispatchableVehicleRepository,
            IncidentRepository incidentRepository,
            IncidentJournal incidentJournal,
            VehicleDispatchService vehicleDispatchService,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.interventionRepository = interventionRepository;
        this.dispatchableVehicleRepository = dispatchableVehicleRepository;
        this.incidentRepository = incidentRepository;
        this.incidentJournal = incidentJournal;
        this.vehicleDispatchService = vehicleDispatchService;
        this.clock = clock;
    }

    @Transactional
    public void execute(long interventionId, int expectedVersion, Set<Long> vehicleIds, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        List<DispatchableVehicle> vehicles = dispatchableVehicleRepository.findAndLock(vehicleIds);
        if (!interventionRepository.lockIfExists(interventionId)) {
            throw new InterventionNotFoundException();
        }
        ProposedIntervention proposal = interventionRepository
                .findProposed(interventionId)
                .filter(proposed -> proposed.version() == expectedVersion)
                .orElseThrow(ProposalAlreadyHandledException::new);
        vehicleDispatchService.checkAvailability(vehicleIds, vehicles);
        Incident incident =
                incidentRepository.findById(proposal.incidentId()).orElseThrow(IncidentNotFoundException::new);
        vehicleDispatchService.startTreatment(incident.id(), incident.version());

        Instant now = clock.instant();
        interventionRepository.validate(interventionId, operatorId, now);
        recordAdjustments(proposal, vehicles, operatorId, now);
        vehicleDispatchService.dispatch(incident.id(), interventionId, vehicles, operatorId, now);
    }

    private void recordAdjustments(
            ProposedIntervention proposal, List<DispatchableVehicle> vehicles, long operatorId, Instant now) {
        Map<Long, String> chosenVehicles =
                vehicles.stream().collect(Collectors.toMap(DispatchableVehicle::id, DispatchableVehicle::name));
        Map<Long, String> proposedVehicles = proposal.vehicles().stream()
                .collect(Collectors.toMap(ProposedVehicle::vehicleId, ProposedVehicle::name));
        recordMissingFrom(
                chosenVehicles, proposedVehicles, IncidentEventType.VEHICLE_REMOVED, proposal, operatorId, now);
        recordMissingFrom(proposedVehicles, chosenVehicles, IncidentEventType.VEHICLE_ADDED, proposal, operatorId, now);
    }

    private void recordMissingFrom(
            Map<Long, String> reference,
            Map<Long, String> vehicleNames,
            IncidentEventType type,
            ProposedIntervention proposal,
            long operatorId,
            Instant now) {
        vehicleNames.forEach((vehicleId, name) -> {
            if (!reference.containsKey(vehicleId)) {
                incidentJournal.record(IncidentEvent.ofIntervention(
                                proposal.incidentId(), proposal.id(), type, now, Map.of("vehicle", name))
                        .decidedBy(operatorId)
                        .about(vehicleId));
            }
        });
    }
}
