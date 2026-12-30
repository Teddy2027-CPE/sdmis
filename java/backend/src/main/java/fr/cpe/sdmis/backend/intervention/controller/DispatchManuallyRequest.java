package fr.cpe.sdmis.backend.intervention.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

record DispatchManuallyRequest(
        @NotNull Long incidentId,

        @NotNull @Schema(description = "Version de l'incident affiché")
        Integer incidentVersion,

        @NotEmpty @Size(max = 50) @Schema(description = "Tous les véhicules à envoyer")
        Set<@NotNull Long> vehicleIds) {}
