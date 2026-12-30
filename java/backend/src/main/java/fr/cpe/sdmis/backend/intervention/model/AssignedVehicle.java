package fr.cpe.sdmis.backend.intervention.model;

import java.time.Instant;

public record AssignedVehicle(
        long vehicleId,
        int radioId,
        String typeCode,
        long stationId,
        VehicleAssignmentStatus status,
        Instant departedAt,
        Instant arrivedAt,
        Instant workCompletedAt,
        Instant returnedAt) {}
