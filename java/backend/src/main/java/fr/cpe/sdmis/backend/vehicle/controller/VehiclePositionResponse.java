package fr.cpe.sdmis.backend.vehicle.controller;

import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.backend.vehicle.model.VehiclePosition;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record VehiclePositionResponse(
        @NotNull GeographicPosition coordinates,
        @NotNull Integer speedKmh,
        @NotNull Integer headingDeg,
        @NotNull Instant recordedAt) {

    static VehiclePositionResponse from(VehiclePosition position) {
        return new VehiclePositionResponse(
                GeographicPosition.from(position.coordinates()),
                position.speedKmh(),
                position.headingDeg(),
                position.recordedAt());
    }
}
