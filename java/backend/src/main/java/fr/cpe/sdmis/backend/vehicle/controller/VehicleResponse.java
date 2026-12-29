package fr.cpe.sdmis.backend.vehicle.controller;

import fr.cpe.sdmis.backend.vehicle.model.Vehicle;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record VehicleResponse(
        @NotNull Long id,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Long stationId,
        @NotNull VehicleStatus status,
        @NotNull Integer version,

        @Schema(description = "Absente tant que le véhicule n'a envoyé aucune position", nullable = true)
        VehiclePositionResponse lastPosition) {

    static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.id(),
                vehicle.radioId(),
                vehicle.typeCode(),
                vehicle.stationId(),
                vehicle.status(),
                vehicle.version(),
                vehicle.lastPosition().map(VehiclePositionResponse::from).orElse(null));
    }
}
