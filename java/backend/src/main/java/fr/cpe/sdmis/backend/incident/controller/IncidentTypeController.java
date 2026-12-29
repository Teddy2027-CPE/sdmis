package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.usecase.ListIncidentTypesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/incident-types")
@Tag(name = "Incidents")
class IncidentTypeController {

    private final ListIncidentTypesUseCase listIncidentTypesUseCase;

    IncidentTypeController(ListIncidentTypesUseCase listIncidentTypesUseCase) {
        this.listIncidentTypesUseCase = listIncidentTypesUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Types d'incidents qu'un opérateur peut déclarer, avec les moyens prévus")
    List<ReportableIncidentTypeResponse> listIncidentTypes(Locale language) {
        return listIncidentTypesUseCase.execute().stream()
                .map(incidentType -> ReportableIncidentTypeResponse.translatedFrom(incidentType, language))
                .toList();
    }
}
