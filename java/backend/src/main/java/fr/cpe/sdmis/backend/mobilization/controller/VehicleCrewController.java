package fr.cpe.sdmis.backend.mobilization.controller;

import fr.cpe.sdmis.backend.mobilization.usecase.AcceptReducedCrewUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ListCrewsUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ResendAlertsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/vehicle-crews")
@Tag(name = "Interventions")
class VehicleCrewController {

    private final ListCrewsUseCase listCrewsUseCase;
    private final ResendAlertsUseCase resendAlertsUseCase;
    private final AcceptReducedCrewUseCase acceptReducedCrewUseCase;

    VehicleCrewController(
            ListCrewsUseCase listCrewsUseCase,
            ResendAlertsUseCase resendAlertsUseCase,
            AcceptReducedCrewUseCase acceptReducedCrewUseCase) {
        this.listCrewsUseCase = listCrewsUseCase;
        this.resendAlertsUseCase = resendAlertsUseCase;
        this.acceptReducedCrewUseCase = acceptReducedCrewUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Équipages des véhicules engagés. Vide si la mobilisation des pompiers est désactivée")
    List<VehicleCrewResponse> listCrews(@RequestParam VehicleCrewFilter status) {
        return switch (status) {
            case ACTIVE ->
                listCrewsUseCase.execute().stream()
                        .map(VehicleCrewResponse::from)
                        .toList();
        };
    }

    @PostMapping("/{assignmentId}/alert-rounds")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Relancer les alertes, y compris vers ceux qui ont refusé (UC07 2c)")
    void resendAlerts(
            @PathVariable long assignmentId,
            @Valid @RequestBody ResendAlertsRequest request,
            @AuthenticationPrincipal Jwt token) {
        resendAlertsUseCase.execute(assignmentId, request.alertRound(), token.getSubject());
    }

    @PostMapping("/{assignmentId}/reduced-crew")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Accepter un équipage réduit (UC07 2c)")
    void acceptReducedCrew(@PathVariable long assignmentId, @AuthenticationPrincipal Jwt token) {
        acceptReducedCrewUseCase.execute(assignmentId, token.getSubject());
    }
}
