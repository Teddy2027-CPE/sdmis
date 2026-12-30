package fr.cpe.sdmis.backend.intervention.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

record ValidateProposalRequest(
        @NotNull @Schema(description = "Version de la proposition affichée")
        Integer version,

        @NotEmpty @Size(max = 50) @Schema(description = "Tous les véhicules à envoyer, proposés ou ajoutés")
        Set<@NotNull Long> vehicleIds) {}
