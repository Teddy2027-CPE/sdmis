package fr.cpe.sdmis.common.frame;

public record Coordinates(double lat, double lon) {

    public Coordinates {
        ValueRange.requireBetween(-90, 90, lat);
        ValueRange.requireBetween(-180, 180, lon);
    }
}
