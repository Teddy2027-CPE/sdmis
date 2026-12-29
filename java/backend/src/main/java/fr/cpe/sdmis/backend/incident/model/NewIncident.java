package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.common.frame.Coordinates;
import java.time.Instant;

public record NewIncident(
        IncidentType type,
        int severity,
        Coordinates position,
        String address,
        String description,
        long reportedBy,
        Instant reportedAt) {}
