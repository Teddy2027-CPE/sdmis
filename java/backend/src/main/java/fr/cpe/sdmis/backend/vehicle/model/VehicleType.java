package fr.cpe.sdmis.backend.vehicle.model;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;

public record VehicleType(long id, String code, LocalizedText label, int minimumCrew) {}
