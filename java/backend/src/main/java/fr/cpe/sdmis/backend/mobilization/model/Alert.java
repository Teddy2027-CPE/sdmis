package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.common.firefighter.AlertStatus;
import java.time.Instant;

public record Alert(
        long id, long interventionId, long assignmentId, long firefighterId, AlertStatus status, Instant expiresAt) {

    public boolean isExpiredAt(Instant now) {
        return status == AlertStatus.EXPIRED || (status == AlertStatus.SENT && !now.isBefore(expiresAt));
    }
}
