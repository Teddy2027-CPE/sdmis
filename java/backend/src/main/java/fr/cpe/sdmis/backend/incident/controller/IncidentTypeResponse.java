package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import jakarta.validation.constraints.NotNull;
import java.util.Locale;

record IncidentTypeResponse(
        @NotNull String code,
        @NotNull String label,
        @NotNull String icon) {

    static IncidentTypeResponse translatedFrom(IncidentType incidentType, Locale language) {
        return new IncidentTypeResponse(
                incidentType.code(), incidentType.label().translatedTo(language), incidentType.icon());
    }
}
