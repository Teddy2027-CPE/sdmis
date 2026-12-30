package fr.cpe.sdmis.backend.intervention.service;

import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentChangedException;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.DispatchableVehicle;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.model.VehiclesDispatched;
import fr.cpe.sdmis.backend.intervention.model.VehiclesUnavailableException;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class VehicleDispatchService {

    private final InterventionRepository interventionRepository;
    private final DispatchableVehicleRepository dispatchableVehicleRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;

    VehicleDispatchService(
            InterventionRepository interventionRepository,
            DispatchableVehicleRepository dispatchableVehicleRepository,
            IncidentRepository incidentRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher) {
        this.interventionRepository = interventionRepository;
        this.dispatchableVehicleRepository = dispatchableVehicleRepository;
        this.incidentRepository = incidentRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
    }

    public void checkAvailability(Set<Long> requestedVehicleIds, List<DispatchableVehicle> vehicles) {
        Set<Long> unknownVehicleIds = new TreeSet<>(requestedVehicleIds);
        vehicles.forEach(vehicle -> unknownVehicleIds.remove(vehicle.id()));
        List<String> unavailableVehicleNames = Stream.concat(
                        vehicles.stream()
                                .filter(vehicle -> !vehicle.available())
                                .map(DispatchableVehicle::name),
                        unknownVehicleIds.stream().map(vehicleId -> "#" + vehicleId))
                .toList();
        if (!unavailableVehicleNames.isEmpty()) {
            throw new VehiclesUnavailableException(unavailableVehicleNames);
        }
    }

    public void startTreatment(long incidentId, int expectedIncidentVersion) {
        if (!incidentRepository.startTreatment(incidentId, expectedIncidentVersion)) {
            throw new IncidentChangedException();
        }
    }

    public void dispatch(
            long incidentId, long interventionId, List<DispatchableVehicle> vehicles, long operatorId, Instant now) {
        Set<Long> vehicleIds =
                Set.copyOf(vehicles.stream().map(DispatchableVehicle::id).toList());
        interventionRepository.assignOnly(interventionId, vehicleIds);
        for (DispatchableVehicle vehicle : vehicles) {
            int version = dispatchableVehicleRepository.markDispatched(vehicle.id());
            eventPublisher.publishEvent(new VehicleStatusChanged(vehicle.id(), VehicleStatus.DISPATCHED, version));
        }
        incidentJournal.record(IncidentEvent.ofIntervention(
                        incidentId,
                        interventionId,
                        IncidentEventType.INTERVENTION_VALIDATED,
                        now,
                        Map.of(
                                "vehicles",
                                vehicles.stream().map(DispatchableVehicle::name).toList()))
                .decidedBy(operatorId));
        eventPublisher.publishEvent(new VehiclesDispatched(interventionId, vehicleIds));
        eventPublisher.publishEvent(new InterventionChanged(interventionId, incidentId));
        eventPublisher.publishEvent(new IncidentChanged(incidentId));
    }
}
