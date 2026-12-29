package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.model.MissingVehicles;
import jakarta.validation.constraints.NotNull;

record MissingVehiclesResponse(
        @NotNull String vehicleTypeCode, @NotNull Integer quantity) {

    static MissingVehiclesResponse from(MissingVehicles missing) {
        return new MissingVehiclesResponse(missing.vehicleTypeCode(), missing.quantity());
    }
}
