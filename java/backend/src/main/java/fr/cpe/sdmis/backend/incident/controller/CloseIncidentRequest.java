package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.shared.web.StorableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CloseIncidentRequest(
        @NotNull @Schema(description = "Version de l'incident affiché")
        Integer version,

        @Size(max = 2000) @StorableText @Schema(description = "Note de clôture, facultative")
        String note) {}
