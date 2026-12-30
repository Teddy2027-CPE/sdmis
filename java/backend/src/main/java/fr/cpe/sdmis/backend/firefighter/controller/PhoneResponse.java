package fr.cpe.sdmis.backend.firefighter.controller;

import fr.cpe.sdmis.backend.firefighter.model.Phone;
import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record PhoneResponse(
        @NotNull Long id,
        @NotNull MobilePlatform platform,
        @NotNull Instant updatedAt) {

    static PhoneResponse from(Phone phone) {
        return new PhoneResponse(phone.id(), phone.platform(), phone.updatedAt());
    }
}
