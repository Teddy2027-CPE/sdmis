package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.ProposedVehicle;
import jakarta.validation.constraints.NotNull;

record ProposedVehicleResponse(
        @NotNull Long vehicleId,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Long stationId,
        Integer distanceMeters) {

    static ProposedVehicleResponse from(ProposedVehicle vehicle) {
        return new ProposedVehicleResponse(
                vehicle.vehicleId(),
                vehicle.radioId(),
                vehicle.typeCode(),
                vehicle.stationId(),
                vehicle.distanceMeters());
    }
}
