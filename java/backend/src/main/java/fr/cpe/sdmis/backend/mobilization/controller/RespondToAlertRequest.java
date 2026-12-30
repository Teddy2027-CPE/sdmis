package fr.cpe.sdmis.backend.mobilization.controller;

import jakarta.validation.constraints.NotNull;

record RespondToAlertRequest(@NotNull AlertDecision response) {}
