package fr.cpe.sdmis.backend.mobilization.model;

public record VehicleCrew(
        long assignmentId,
        long interventionId,
        long incidentId,
        long vehicleId,
        String vehicleName,
        int alertRound,
        boolean complete,
        int minimumSize,
        int size,
        int pendingAlertCount) {

    public int missingFirefighterCount() {
        return complete ? 0 : Math.max(0, minimumSize - size - pendingAlertCount);
    }

    public boolean hasReachedItsMinimum() {
        return size >= minimumSize;
    }
}
