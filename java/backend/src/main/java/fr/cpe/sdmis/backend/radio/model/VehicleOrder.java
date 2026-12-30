package fr.cpe.sdmis.backend.radio.model;

public record VehicleOrder(long id, long vehicleId, long interventionId, long incidentId, VehicleOrderType type) {}
