package fr.cpe.sdmis.backend.firefighter.controller;

import fr.cpe.sdmis.backend.shared.web.StorableText;
import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record RegisterPhoneRequest(
        @NotBlank @Size(max = 512) @StorableText String token,
        @NotNull MobilePlatform platform) {}
