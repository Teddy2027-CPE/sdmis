package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.model.ReportableIncidentType;
import fr.cpe.sdmis.backend.incident.model.RequiredVehicles;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Locale;

record ReportableIncidentTypeResponse(
        @NotNull String code,
        @NotNull String label,
        @NotNull String icon,

        @NotNull @Schema(description = "Moyens prévus pour chaque gravité")
        List<RequiredVehiclesResponse> requiredVehicles) {

    static ReportableIncidentTypeResponse translatedFrom(ReportableIncidentType reportableType, Locale language) {
        return new ReportableIncidentTypeResponse(
                reportableType.type().code(),
                reportableType.type().label().translatedTo(language),
                reportableType.type().icon(),
                reportableType.requiredVehicles().stream()
                        .map(RequiredVehiclesResponse::from)
                        .toList());
    }

    record RequiredVehiclesResponse(
            @NotNull Integer severity,
            @NotNull String vehicleTypeCode,
            @NotNull Integer quantity) {

        static RequiredVehiclesResponse from(RequiredVehicles requiredVehicles) {
            return new RequiredVehiclesResponse(
                    requiredVehicles.severity(), requiredVehicles.vehicleTypeCode(), requiredVehicles.quantity());
        }
    }
}
