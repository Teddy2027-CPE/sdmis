package fr.cpe.sdmis.backend.radio.controller;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

record ReceivedFrameRequest(
        @NotNull @Schema(description = "Trame en clair, en base64", type = "string", format = "byte")
        byte[] frame,

        @NotNull @Schema(description = "Heure de réception radio")
        Instant receivedAt) {}
