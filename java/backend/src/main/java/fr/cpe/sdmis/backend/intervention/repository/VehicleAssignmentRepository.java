package fr.cpe.sdmis.backend.intervention.repository;

import fr.cpe.sdmis.backend.intervention.model.ActiveAssignment;
import fr.cpe.sdmis.backend.intervention.model.DispatchedIntervention;
import fr.cpe.sdmis.backend.intervention.model.VehicleAssignmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VehicleAssignmentRepository {

    Optional<ActiveAssignment> findActiveByVehicleId(long vehicleId);

    void advance(long assignmentId, VehicleAssignmentStatus status, Instant recordedAt);

    List<DispatchedIntervention> findDispatchedOfOpenIncidents();
}
