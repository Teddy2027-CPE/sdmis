package fr.cpe.sdmis.backend.intervention.model;

public record AvailableVehicle(
        long vehicleId, int radioId, String typeCode, long stationId, int distanceMeters, boolean compatible) {}
