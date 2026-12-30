package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.usecase.CancelIncidentUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/incidents/{incidentId}/cancellation")
@Tag(name = "Incidents")
class IncidentCancellationController {

    private final CancelIncidentUseCase cancelIncidentUseCase;

    IncidentCancellationController(CancelIncidentUseCase cancelIncidentUseCase) {
        this.cancelIncidentUseCase = cancelIncidentUseCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler un incident avant tout envoi : fausse alerte ou doublon (UC06)")
    void cancelIncident(
            @PathVariable long incidentId,
            @Valid @RequestBody CancelIncidentRequest request,
            @AuthenticationPrincipal Jwt token) {
        cancelIncidentUseCase.execute(
                incidentId, request.version(), request.reason().strip(), token.getSubject());
    }
}
