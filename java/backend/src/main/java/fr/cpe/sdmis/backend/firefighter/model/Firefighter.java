package fr.cpe.sdmis.backend.firefighter.model;

import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Instant;

public record Firefighter(
        long id,
        String firstName,
        String lastName,
        Station station,
        FirefighterStatus status,
        Instant statusChangedAt,
        int version) {}
