package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.DispatchedIntervention;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

record DispatchedInterventionResponse(
        @NotNull Long id,
        @NotNull Long incidentId,
        @NotNull String status,
        @NotNull Instant validatedAt,
        @NotNull List<AssignedVehicleResponse> vehicles,
        @NotNull Integer version) {

    static DispatchedInterventionResponse from(DispatchedIntervention intervention) {
        return new DispatchedInterventionResponse(
                intervention.id(),
                intervention.incidentId(),
                intervention.status().name(),
                intervention.validatedAt(),
                intervention.vehicles().stream()
                        .map(AssignedVehicleResponse::from)
                        .toList(),
                intervention.version());
    }
}
