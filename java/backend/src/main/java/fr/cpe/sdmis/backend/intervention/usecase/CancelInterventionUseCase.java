package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.intervention.model.ActiveIntervention;
import fr.cpe.sdmis.backend.intervention.model.InterventionCancelled;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.model.InterventionChangedException;
import fr.cpe.sdmis.backend.intervention.model.InterventionNotFoundException;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.intervention.service.InterventionProgressService;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CancelInterventionUseCase {

    private final AccountRepository accountRepository;
    private final InterventionRepository interventionRepository;
    private final DispatchableVehicleRepository dispatchableVehicleRepository;
    private final InterventionProgressService interventionProgressService;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    CancelInterventionUseCase(
            AccountRepository accountRepository,
            InterventionRepository interventionRepository,
            DispatchableVehicleRepository dispatchableVehicleRepository,
            InterventionProgressService interventionProgressService,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.interventionRepository = interventionRepository;
        this.dispatchableVehicleRepository = dispatchableVehicleRepository;
        this.interventionProgressService = interventionProgressService;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void execute(long interventionId, int expectedVersion, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        Set<Long> vehicleIds = interventionRepository.findActiveVehicleIds(interventionId);
        if (!vehicleIds.isEmpty()) {
            dispatchableVehicleRepository.findAndLock(vehicleIds);
        }
        if (!interventionRepository.lockIfExists(interventionId)) {
            throw new InterventionNotFoundException();
        }
        ActiveIntervention intervention = interventionRepository
                .findActive(interventionId)
                .filter(active -> active.cancellable() && active.version() == expectedVersion)
                .orElseThrow(InterventionChangedException::new);

        Instant now = clock.instant();
        recallVehicles(interventionId, vehicleIds);
        interventionProgressService.endIfNobodyWorks(interventionId, intervention.incidentId(), now);
        incidentJournal.record(IncidentEvent.ofIntervention(
                        intervention.incidentId(),
                        interventionId,
                        IncidentEventType.INTERVENTION_CANCELLED,
                        now,
                        Map.of())
                .decidedBy(operatorId));
        eventPublisher.publishEvent(new InterventionChanged(interventionId, intervention.incidentId()));
        eventPublisher.publishEvent(new IncidentChanged(intervention.incidentId()));
    }

    private void recallVehicles(long interventionId, Set<Long> vehicleIds) {
        if (vehicleIds.isEmpty()) {
            return;
        }
        interventionRepository.cancelAssignments(interventionId);
        dispatchableVehicleRepository
                .recall(vehicleIds)
                .forEach(vehicle -> eventPublisher.publishEvent(
                        new VehicleStatusChanged(vehicle.id(), vehicle.status(), vehicle.version())));
        eventPublisher.publishEvent(new InterventionCancelled(interventionId, vehicleIds));
    }
}
