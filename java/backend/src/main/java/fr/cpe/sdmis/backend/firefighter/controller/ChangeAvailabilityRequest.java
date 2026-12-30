package fr.cpe.sdmis.backend.firefighter.controller;

import jakarta.validation.constraints.NotNull;

record ChangeAvailabilityRequest(
        @NotNull Boolean available, @NotNull Integer version) {}
