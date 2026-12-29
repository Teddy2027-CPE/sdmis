package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;

public record IncidentType(long id, String code, LocalizedText label, String icon) {}
