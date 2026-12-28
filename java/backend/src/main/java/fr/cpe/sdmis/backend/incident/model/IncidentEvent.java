package fr.cpe.sdmis.backend.incident.model;

import java.time.Instant;
import java.util.Map;

public record IncidentEvent(
        long incidentId, IncidentEventType type, Long authorId, Instant recordedAt, Map<String, Object> details) {

    private static final int DETAILS_VERSION = 1;

    public static IncidentEvent reported(Incident incident, long authorId) {
        return new IncidentEvent(
                incident.id(),
                IncidentEventType.INCIDENT_REPORTED,
                authorId,
                incident.reportedAt(),
                Map.of(
                        "v", DETAILS_VERSION,
                        "incidentType", incident.type().label().translations(),
                        "severity", incident.severity()));
    }
}
