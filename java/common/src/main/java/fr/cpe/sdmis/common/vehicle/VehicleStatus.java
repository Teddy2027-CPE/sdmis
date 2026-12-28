package fr.cpe.sdmis.common.vehicle;

public enum VehicleStatus {
    AVAILABLE,
    DISPATCHED,
    EN_ROUTE,
    ON_SITE,
    RETURNING,
    UNAVAILABLE;

    public boolean isOnIntervention() {
        return this != AVAILABLE && this != UNAVAILABLE;
    }
}
