package fr.cpe.sdmis.common.notification;

public record IncidentToProcess(long incidentId, Long reinforcementRequestId) {

    public static final String CHANNEL = "incident_to_process";

    private static final int FORMAT_VERSION = 1;

    public static IncidentToProcess withoutReinforcement(long incidentId) {
        return new IncidentToProcess(incidentId, null);
    }

    public String toJson() {
        return "{\"v\":%d,\"incidentId\":%d,\"reinforcementRequestId\":%s}"
                .formatted(FORMAT_VERSION, incidentId, reinforcementRequestId);
    }
}
