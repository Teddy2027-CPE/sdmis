package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.incident.IncidentStatus;

public record AlertedIncident(
        long id,
        String typeCode,
        LocalizedText typeLabel,
        int severity,
        IncidentStatus status,
        String address,
        Coordinates position) {}
