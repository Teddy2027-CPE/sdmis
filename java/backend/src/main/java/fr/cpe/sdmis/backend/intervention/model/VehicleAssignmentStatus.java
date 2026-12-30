package fr.cpe.sdmis.backend.intervention.model;

public enum VehicleAssignmentStatus {
    PROPOSED,
    REMOVED,
    DISPATCHED,
    EN_ROUTE,
    ON_SITE,
    RETURNING,
    COMPLETED,
    CANCELLED,
    INTERRUPTED;

    public boolean comesBefore(VehicleAssignmentStatus next) {
        return compareTo(next) < 0;
    }
}
