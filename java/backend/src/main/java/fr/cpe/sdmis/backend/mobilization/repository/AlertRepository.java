package fr.cpe.sdmis.backend.mobilization.repository;

import fr.cpe.sdmis.backend.mobilization.model.Alert;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AlertRepository {

    List<Long> findAndLockNextFirefighters(VehicleCrew crew, int count);

    long send(VehicleCrew crew, long firefighterId, Instant sentAt, Instant expiresAt);

    Optional<Alert> findOwnedBy(long firefighterId, long alertId);

    void changeStatus(long alertId, AlertStatus status, Instant respondedAt);

    List<Long> findInterventionsWithOverdueAlerts(Instant now);

    List<Alert> expireOverdue(long interventionId, Instant now);

    List<Alert> cancelPending(long assignmentId);

    List<ReceivedAlert> findLatest(long firefighterId, Optional<AlertStatus> status, int limit);

    Optional<ReceivedAlert> findReceived(long firefighterId, long alertId);
}
