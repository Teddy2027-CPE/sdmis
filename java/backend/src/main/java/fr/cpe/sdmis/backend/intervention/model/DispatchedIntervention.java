package fr.cpe.sdmis.backend.intervention.model;

import java.time.Instant;
import java.util.List;

public record DispatchedIntervention(
        long id,
        long incidentId,
        InterventionStatus status,
        Instant validatedAt,
        List<AssignedVehicle> vehicles,
        int version) {}
