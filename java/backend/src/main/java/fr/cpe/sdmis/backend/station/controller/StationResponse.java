package fr.cpe.sdmis.backend.station.controller;

import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.backend.station.model.Station;
import jakarta.validation.constraints.NotNull;

public record StationResponse(
        @NotNull Long id,
        @NotNull String name,
        @NotNull String address,
        @NotNull GeographicPosition position) {

    public static StationResponse from(Station station) {
        return new StationResponse(
                station.id(), station.name(), station.address(), GeographicPosition.from(station.position()));
    }
}
