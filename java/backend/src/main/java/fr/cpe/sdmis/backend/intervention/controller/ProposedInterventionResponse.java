package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import jakarta.validation.constraints.NotNull;
import java.util.List;

record ProposedInterventionResponse(
        @NotNull Long id,
        @NotNull Long incidentId,
        @NotNull Integer firefighterCount,
        @NotNull List<ProposedVehicleResponse> vehicles,
        @NotNull List<MissingVehiclesResponse> missingVehicles,
        @NotNull Integer version) {

    static ProposedInterventionResponse from(ProposedIntervention intervention) {
        return new ProposedInterventionResponse(
                intervention.id(),
                intervention.incidentId(),
                intervention.firefighterCount(),
                intervention.vehicles().stream()
                        .map(ProposedVehicleResponse::from)
                        .toList(),
                intervention.missingVehicles().stream()
                        .map(MissingVehiclesResponse::from)
                        .toList(),
                intervention.version());
    }
}
