package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.time.Instant;

public record Incident(
        long id,
        IncidentType type,
        int severity,
        IncidentStatus status,
        Coordinates position,
        String address,
        String description,
        Instant reportedAt,
        int version) {}
