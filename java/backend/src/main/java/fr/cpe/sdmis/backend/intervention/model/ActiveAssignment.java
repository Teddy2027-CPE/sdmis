package fr.cpe.sdmis.backend.intervention.model;

public record ActiveAssignment(
        long id,
        long interventionId,
        long incidentId,
        int radioNumber,
        VehicleAssignmentStatus status,
        String vehicleName) {}
