package fr.cpe.sdmis.backend.intervention.model;

import java.util.List;

public record ProposedIntervention(
        long id,
        long incidentId,
        int firefighterCount,
        List<ProposedVehicle> vehicles,
        List<MissingVehicles> missingVehicles,
        int version) {}
