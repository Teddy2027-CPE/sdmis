package fr.cpe.sdmis.backend.vehicle.model;

import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.util.Optional;

public record Vehicle(
        long id,
        int radioId,
        String typeCode,
        long stationId,
        VehicleStatus status,
        int version,
        Optional<VehiclePosition> lastPosition) {}
