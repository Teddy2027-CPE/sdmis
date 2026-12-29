package fr.cpe.sdmis.backend.vehicle.model;

import fr.cpe.sdmis.common.vehicle.VehicleStatus;

public record VehicleStatusChanged(long vehicleId, VehicleStatus status, int version) {}
