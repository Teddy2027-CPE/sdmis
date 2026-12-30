package fr.cpe.sdmis.backend.mobilization.controller;

import fr.cpe.sdmis.backend.mobilization.model.AlertedIncident;
import fr.cpe.sdmis.backend.mobilization.model.AlertedVehicle;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.backend.shared.web.ReferenceResponse;
import fr.cpe.sdmis.backend.station.controller.StationResponse;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Locale;

record AlertResponse(
        @NotNull Long id,
        @NotNull AlertStatus status,
        @NotNull Instant sentAt,
        @NotNull Instant expiresAt,
        Instant respondedAt,
        @NotNull Long interventionId,
        @NotNull IncidentSummary incident,
        @NotNull VehicleSummary vehicle,
        @NotNull StationResponse station) {

    static AlertResponse from(ReceivedAlert alert, Locale language) {
        return new AlertResponse(
                alert.id(),
                alert.status(),
                alert.sentAt(),
                alert.expiresAt(),
                alert.respondedAt(),
                alert.interventionId(),
                IncidentSummary.from(alert.incident(), language),
                VehicleSummary.from(alert.vehicle(), language),
                StationResponse.from(alert.station()));
    }

    record IncidentSummary(
            @NotNull Long id,
            @NotNull ReferenceResponse type,
            @NotNull Integer severity,
            @NotNull IncidentStatus status,
            String address,
            @NotNull GeographicPosition position) {

        static IncidentSummary from(AlertedIncident incident, Locale language) {
            return new IncidentSummary(
                    incident.id(),
                    ReferenceResponse.translatedFrom(incident.typeCode(), incident.typeLabel(), language),
                    incident.severity(),
                    incident.status(),
                    incident.address(),
                    GeographicPosition.from(incident.position()));
        }
    }

    record VehicleSummary(
            @NotNull Long id,
            @NotNull String licensePlate,
            @NotNull ReferenceResponse type,
            @NotNull VehicleStatus status) {

        static VehicleSummary from(AlertedVehicle vehicle, Locale language) {
            return new VehicleSummary(
                    vehicle.id(),
                    vehicle.licensePlate(),
                    ReferenceResponse.translatedFrom(vehicle.typeCode(), vehicle.typeLabel(), language),
                    vehicle.status());
        }
    }
}
