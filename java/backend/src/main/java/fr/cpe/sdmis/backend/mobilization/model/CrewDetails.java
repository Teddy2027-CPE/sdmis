package fr.cpe.sdmis.backend.mobilization.model;

import java.util.List;

public record CrewDetails(VehicleCrew crew, List<CrewMember> members) {}
