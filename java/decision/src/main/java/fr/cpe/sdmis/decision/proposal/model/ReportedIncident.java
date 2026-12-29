package fr.cpe.sdmis.decision.proposal.model;

import java.util.List;

public record ReportedIncident(long id, int severity, List<RequiredVehicles> requiredVehicles) {}
