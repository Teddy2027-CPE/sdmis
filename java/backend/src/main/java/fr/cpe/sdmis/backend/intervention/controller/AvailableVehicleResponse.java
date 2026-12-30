package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.AvailableVehicle;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

record AvailableVehicleResponse(
        @NotNull Long vehicleId,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Long stationId,
        @NotNull Integer distanceMeters,

        @NotNull @Schema(description = "Type de véhicule prévu pour ce type d'incident")
        Boolean compatible) {

    static AvailableVehicleResponse from(AvailableVehicle vehicle) {
        return new AvailableVehicleResponse(
                vehicle.vehicleId(),
                vehicle.radioId(),
                vehicle.typeCode(),
                vehicle.stationId(),
                vehicle.distanceMeters(),
                vehicle.compatible());
    }
}
