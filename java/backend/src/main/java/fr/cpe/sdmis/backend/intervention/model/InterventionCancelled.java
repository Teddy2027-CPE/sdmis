package fr.cpe.sdmis.backend.intervention.model;

import java.util.Set;

public record InterventionCancelled(long interventionId, Set<Long> vehicleIds) {}
