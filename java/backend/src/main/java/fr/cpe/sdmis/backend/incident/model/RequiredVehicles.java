package fr.cpe.sdmis.backend.incident.model;

public record RequiredVehicles(long incidentTypeId, int severity, String vehicleTypeCode, int quantity) {}
