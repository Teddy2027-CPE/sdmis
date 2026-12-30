package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import java.time.Instant;

public record ReceivedAlert(
        long id,
        AlertStatus status,
        Instant sentAt,
        Instant expiresAt,
        Instant respondedAt,
        long interventionId,
        AlertedIncident incident,
        AlertedVehicle vehicle,
        Station station) {}
