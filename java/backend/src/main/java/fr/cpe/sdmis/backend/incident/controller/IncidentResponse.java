package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Locale;

record IncidentResponse(
        @NotNull Long id,
        @NotNull IncidentTypeResponse type,
        @NotNull Integer severity,
        @NotNull IncidentStatus status,
        @NotNull GeographicPosition position,
        String address,
        String description,
        @NotNull Instant reportedAt,
        @NotNull Integer version) {

    static IncidentResponse translatedFrom(Incident incident, Locale language) {
        return new IncidentResponse(
                incident.id(),
                IncidentTypeResponse.translatedFrom(incident.type(), language),
                incident.severity(),
                incident.status(),
                GeographicPosition.from(incident.position()),
                incident.address(),
                incident.description(),
                incident.reportedAt(),
                incident.version());
    }
}
