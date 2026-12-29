package fr.cpe.sdmis.backend.vehicle.model;

import fr.cpe.sdmis.common.frame.Coordinates;
import java.time.Instant;

public record VehiclePosition(Coordinates coordinates, int speedKmh, int headingDeg, Instant recordedAt) {}
