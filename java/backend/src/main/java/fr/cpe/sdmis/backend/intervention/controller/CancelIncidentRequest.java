package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.shared.web.StorableText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CancelIncidentRequest(
        @NotNull @Schema(description = "Version de l'incident affiché")
        Integer version,

        @NotBlank @Size(max = 2000) @StorableText @Schema(example = "Doublon")
        String reason) {}
