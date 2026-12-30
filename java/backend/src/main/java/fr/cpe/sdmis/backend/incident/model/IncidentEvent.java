package fr.cpe.sdmis.backend.incident.model;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public record IncidentEvent(
        long incidentId,
        Long interventionId,
        Long vehicleId,
        IncidentEventType type,
        Long authorId,
        Instant recordedAt,
        Map<String, Object> details) {

    private static final int DETAILS_VERSION = 1;

    public static IncidentEvent reported(Incident incident, long authorId) {
        return new IncidentEvent(
                incident.id(),
                null,
                null,
                IncidentEventType.INCIDENT_REPORTED,
                authorId,
                incident.reportedAt(),
                Map.of(
                        "v", DETAILS_VERSION,
                        "incidentType", incident.type().label().translations(),
                        "severity", incident.severity()));
    }

    public static IncidentEvent ofIncident(
            long incidentId, IncidentEventType type, Instant recordedAt, Map<String, Object> details) {
        return new IncidentEvent(incidentId, null, null, type, null, recordedAt, withVersion(details));
    }

    public static IncidentEvent ofIntervention(
            long incidentId,
            long interventionId,
            IncidentEventType type,
            Instant recordedAt,
            Map<String, Object> details) {
        return new IncidentEvent(incidentId, interventionId, null, type, null, recordedAt, withVersion(details));
    }

    public IncidentEvent decidedBy(long operatorId) {
        return new IncidentEvent(incidentId, interventionId, vehicleId, type, operatorId, recordedAt, details);
    }

    private static Map<String, Object> withVersion(Map<String, Object> details) {
        Map<String, Object> versionedDetails = new HashMap<>(details);
        versionedDetails.put("v", DETAILS_VERSION);
        return versionedDetails;
    }

    public IncidentEvent about(long concernedVehicleId) {
        return new IncidentEvent(incidentId, interventionId, concernedVehicleId, type, authorId, recordedAt, details);
    }
}
