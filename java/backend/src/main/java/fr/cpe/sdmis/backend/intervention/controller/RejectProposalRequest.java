package fr.cpe.sdmis.backend.intervention.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record RejectProposalRequest(
        @NotNull @Schema(description = "Version de la proposition affichée")
        Integer version) {}
