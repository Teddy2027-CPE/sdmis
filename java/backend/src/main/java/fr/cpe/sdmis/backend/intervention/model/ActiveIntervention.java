package fr.cpe.sdmis.backend.intervention.model;

public record ActiveIntervention(long id, long incidentId, boolean cancellable, int version) {}
