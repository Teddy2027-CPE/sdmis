package fr.cpe.sdmis.backend.shared.web;

import fr.cpe.sdmis.common.frame.Coordinates;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record GeographicPosition(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lon) {

    public static GeographicPosition from(Coordinates coordinates) {
        return new GeographicPosition(coordinates.lat(), coordinates.lon());
    }

    public Coordinates toCoordinates() {
        return new Coordinates(lat, lon);
    }
}
