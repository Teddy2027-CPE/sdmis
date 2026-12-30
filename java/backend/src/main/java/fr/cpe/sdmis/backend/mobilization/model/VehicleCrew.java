package fr.cpe.sdmis.backend.mobilization.model;

public record VehicleCrew(
        long assignmentId,
        long interventionId,
        long incidentId,
        long vehicleId,
        int radioId,
        String typeCode,
        boolean departed,
        int alertRound,
        boolean complete,
        int minimumSize,
        int size,
        int pendingAlertCount) {

    public String vehicleName() {
        return typeCode + " " + radioId;
    }

    public int missingFirefighterCount() {
        return complete ? 0 : Math.max(0, minimumSize - size - pendingAlertCount);
    }

    public boolean hasReachedItsMinimum() {
        return size >= minimumSize;
    }
}
