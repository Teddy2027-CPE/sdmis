package fr.cpe.sdmis.decision.proposal.model;

public record AvailableVehicle(
        long id, long stationId, String typeCode, int minimumCrew, int distanceMeters, boolean alreadyProposed) {}
