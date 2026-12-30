package fr.cpe.sdmis.backend.mobilization.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record ResendAlertsRequest(
        @NotNull @Schema(description = "Relance affichée : évite que deux opérateurs relancent en même temps")
        Integer alertRound) {}
