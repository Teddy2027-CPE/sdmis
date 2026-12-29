package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.usecase.IncidentReport;
import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.backend.shared.web.StorableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record ReportIncidentRequest(
        @NotBlank @StorableText @Schema(description = "Code d'un type de `GET /incident-types`", example = "HOUSE_FIRE")
        String typeCode,

        @NotNull @Min(1) @Max(3) @Schema(description = "1 faible, 2 moyenne, 3 forte")
        Integer severity,

        @NotNull @Valid GeographicPosition position,

        @Size(max = 255) @StorableText @Schema(description = "Absente si l'incident est placé sur la carte")
        String address,

        @Size(max = 2000) @StorableText String description) {

    IncidentReport toIncidentReport() {
        return new IncidentReport(typeCode, severity, position.toCoordinates(), address, description);
    }
}
