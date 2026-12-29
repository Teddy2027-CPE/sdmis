package fr.cpe.sdmis.common.incident;

public enum IncidentStatus {
    REPORTED,
    AWAITING_VALIDATION,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    CANCELLED;

    public boolean isOpen() {
        return this != CLOSED && this != CANCELLED;
    }
}
