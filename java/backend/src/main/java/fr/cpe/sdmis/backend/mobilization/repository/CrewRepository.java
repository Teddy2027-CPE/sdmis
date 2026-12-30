package fr.cpe.sdmis.backend.mobilization.repository;

import fr.cpe.sdmis.backend.mobilization.model.CrewMember;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface CrewRepository {

    List<VehicleCrew> findActive(long interventionId, Set<Long> vehicleIds);

    Optional<VehicleCrew> findActive(long assignmentId);

    List<VehicleCrew> findAllActive();

    List<CrewMember> findMembers(long assignmentId);

    void startNextAlertRound(long assignmentId);

    List<VehicleCrew> findStillMobilized(long vehicleId);

    void addAlerted(long alertId, long firefighterId, Instant mobilizedAt);

    void markComplete(long assignmentId, Instant completeAt);

    void release(long assignmentId, Instant releasedAt);
}
