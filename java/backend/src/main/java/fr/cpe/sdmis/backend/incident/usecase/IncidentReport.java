package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.common.frame.Coordinates;

public record IncidentReport(String typeCode, int severity, Coordinates position, String address, String description) {}
