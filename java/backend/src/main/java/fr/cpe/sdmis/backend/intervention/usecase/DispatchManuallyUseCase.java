package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentChangedException;
import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.DispatchableVehicle;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.intervention.service.VehicleDispatchService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DispatchManuallyUseCase {

    private final AccountRepository accountRepository;
    private final InterventionRepository interventionRepository;
    private final DispatchableVehicleRepository dispatchableVehicleRepository;
    private final IncidentRepository incidentRepository;
    private final VehicleDispatchService vehicleDispatchService;
    private final Clock clock;

    DispatchManuallyUseCase(
            AccountRepository accountRepository,
            InterventionRepository interventionRepository,
            DispatchableVehicleRepository dispatchableVehicleRepository,
            IncidentRepository incidentRepository,
            VehicleDispatchService vehicleDispatchService,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.interventionRepository = interventionRepository;
        this.dispatchableVehicleRepository = dispatchableVehicleRepository;
        this.incidentRepository = incidentRepository;
        this.vehicleDispatchService = vehicleDispatchService;
        this.clock = clock;
    }

    @Transactional
    public long execute(long incidentId, int expectedIncidentVersion, Set<Long> vehicleIds, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        incidentRepository.findById(incidentId).orElseThrow(IncidentNotFoundException::new);
        List<DispatchableVehicle> vehicles = dispatchableVehicleRepository.findAndLock(vehicleIds);
        vehicleDispatchService.startTreatment(incidentId, expectedIncidentVersion);
        if (interventionRepository.hasProposal(incidentId)) {
            throw new IncidentChangedException();
        }
        vehicleDispatchService.checkAvailability(vehicleIds, vehicles);

        Instant now = clock.instant();
        long interventionId = interventionRepository.createManual(incidentId, operatorId, now);
        vehicleDispatchService.dispatch(incidentId, interventionId, vehicles, operatorId, now);
        return interventionId;
    }
}
