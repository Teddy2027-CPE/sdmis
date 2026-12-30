package fr.cpe.sdmis.backend.intervention.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record CancelInterventionRequest(
        @NotNull @Schema(description = "Version de l'intervention affichée")
        Integer version) {}
