package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;

public record AlertedVehicle(
        long id, String licensePlate, String typeCode, LocalizedText typeLabel, VehicleStatus status) {}
