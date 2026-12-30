package fr.cpe.sdmis.backend.intervention.model;

import java.util.Set;

public record VehiclesDispatched(long interventionId, Set<Long> vehicleIds) {}
