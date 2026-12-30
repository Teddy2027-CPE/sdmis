package fr.cpe.sdmis.backend.radio.model;

public record UnansweredOrder(
        long vehicleId, int radioId, String typeCode, long incidentId, VehicleOrderType orderType) {}
