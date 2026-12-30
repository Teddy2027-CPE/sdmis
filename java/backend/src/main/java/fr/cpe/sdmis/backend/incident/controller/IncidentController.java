package fr.cpe.sdmis.backend.incident.controller;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.usecase.CloseIncidentUseCase;
import fr.cpe.sdmis.backend.incident.usecase.GetIncidentUseCase;
import fr.cpe.sdmis.backend.incident.usecase.ListOpenIncidentsUseCase;
import fr.cpe.sdmis.backend.incident.usecase.ReportIncidentUseCase;
import fr.cpe.sdmis.backend.shared.web.ApiPathConfiguration;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/incidents")
@Tag(name = "Incidents")
class IncidentController {

    private static final String INCIDENTS_PATH = ApiPathConfiguration.API_PREFIX + "/incidents/";

    private final ReportIncidentUseCase reportIncidentUseCase;
    private final GetIncidentUseCase getIncidentUseCase;
    private final ListOpenIncidentsUseCase listOpenIncidentsUseCase;
    private final CloseIncidentUseCase closeIncidentUseCase;

    IncidentController(
            ReportIncidentUseCase reportIncidentUseCase,
            GetIncidentUseCase getIncidentUseCase,
            ListOpenIncidentsUseCase listOpenIncidentsUseCase,
            CloseIncidentUseCase closeIncidentUseCase) {
        this.reportIncidentUseCase = reportIncidentUseCase;
        this.getIncidentUseCase = getIncidentUseCase;
        this.listOpenIncidentsUseCase = listOpenIncidentsUseCase;
        this.closeIncidentUseCase = closeIncidentUseCase;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'SIMULATED_OPERATOR')")
    @Operation(summary = "Déclarer un incident")
    ResponseEntity<IncidentResponse> reportIncident(
            @Valid @RequestBody ReportIncidentRequest request, @AuthenticationPrincipal Jwt token, Locale language) {
        Incident incident = reportIncidentUseCase.execute(request.toIncidentReport(), token.getSubject());
        return ResponseEntity.created(URI.create(INCIDENTS_PATH + incident.id()))
                .body(IncidentResponse.translatedFrom(incident, language));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Incidents ni clos ni annulés, du plus récent au plus ancien")
    List<IncidentResponse> listIncidents(@RequestParam IncidentFilter status, Locale language) {
        return switch (status) {
            case OPEN ->
                listOpenIncidentsUseCase.execute().stream()
                        .map(incident -> IncidentResponse.translatedFrom(incident, language))
                        .toList();
        };
    }

    @GetMapping("/{incidentId}")
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Détail d'un incident")
    IncidentResponse getIncident(@PathVariable long incidentId, Locale language) {
        return IncidentResponse.translatedFrom(getIncidentUseCase.execute(incidentId), language);
    }

    @PostMapping("/{incidentId}/closure")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Clôturer un incident résolu (UC06)")
    void closeIncident(
            @PathVariable long incidentId,
            @Valid @RequestBody CloseIncidentRequest request,
            @AuthenticationPrincipal Jwt token) {
        closeIncidentUseCase.execute(incidentId, request.version(), request.note(), token.getSubject());
    }
}
