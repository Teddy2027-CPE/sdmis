package fr.cpe.sdmis.backend.incident.model;

import java.util.List;

public record ReportableIncidentType(IncidentType type, List<RequiredVehicles> requiredVehicles) {}
