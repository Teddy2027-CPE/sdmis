package fr.cpe.sdmis.backend.intervention.model;

import fr.cpe.sdmis.common.vehicle.VehicleStatus;

public record RecalledVehicle(long id, VehicleStatus status, int version) {}
