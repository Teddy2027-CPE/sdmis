package fr.cpe.sdmis.backend.firefighter.controller;

import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.station.controller.StationResponse;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record ProfileResponse(
        @NotNull Long id,
        @NotNull String firstName,
        @NotNull String lastName,
        @NotNull StationResponse station,
        @NotNull FirefighterStatus status,
        @NotNull Instant statusChangedAt,
        @NotNull Boolean statusEditable,
        @NotNull Integer version) {

    static ProfileResponse from(Firefighter firefighter) {
        return new ProfileResponse(
                firefighter.id(),
                firefighter.firstName(),
                firefighter.lastName(),
                StationResponse.from(firefighter.station()),
                firefighter.status(),
                firefighter.statusChangedAt(),
                firefighter.status().isEditable(),
                firefighter.version());
    }
}
