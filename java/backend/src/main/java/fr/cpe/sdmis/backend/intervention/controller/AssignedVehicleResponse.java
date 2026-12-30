package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.AssignedVehicle;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record AssignedVehicleResponse(
        @NotNull Long vehicleId,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Long stationId,
        @NotNull String status,
        Instant departedAt,
        Instant arrivedAt,
        Instant workCompletedAt,
        Instant returnedAt) {

    static AssignedVehicleResponse from(AssignedVehicle vehicle) {
        return new AssignedVehicleResponse(
                vehicle.vehicleId(),
                vehicle.radioId(),
                vehicle.typeCode(),
                vehicle.stationId(),
                vehicle.status().name(),
                vehicle.departedAt(),
                vehicle.arrivedAt(),
                vehicle.workCompletedAt(),
                vehicle.returnedAt());
    }
}
