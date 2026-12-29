package fr.cpe.sdmis.backend.radio.model;

import fr.cpe.sdmis.common.vehicle.VehicleStatus;

public record RadioVehicle(long id, int radioId, VehicleStatus status) {}
