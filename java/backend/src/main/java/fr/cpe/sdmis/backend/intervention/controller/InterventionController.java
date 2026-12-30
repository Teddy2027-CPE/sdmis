package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.usecase.CancelInterventionUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.DispatchManuallyUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.ListProposedInterventionsUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.RejectProposalUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.ValidateProposalUseCase;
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
@RequestMapping("/interventions")
@Tag(name = "Interventions")
class InterventionController {

    private final ListProposedInterventionsUseCase listProposedInterventionsUseCase;
    private final ValidateProposalUseCase validateProposalUseCase;
    private final RejectProposalUseCase rejectProposalUseCase;
    private final DispatchManuallyUseCase dispatchManuallyUseCase;
    private final CancelInterventionUseCase cancelInterventionUseCase;

    InterventionController(
            ListProposedInterventionsUseCase listProposedInterventionsUseCase,
            ValidateProposalUseCase validateProposalUseCase,
            RejectProposalUseCase rejectProposalUseCase,
            DispatchManuallyUseCase dispatchManuallyUseCase,
            CancelInterventionUseCase cancelInterventionUseCase) {
        this.listProposedInterventionsUseCase = listProposedInterventionsUseCase;
        this.validateProposalUseCase = validateProposalUseCase;
        this.rejectProposalUseCase = rejectProposalUseCase;
        this.dispatchManuallyUseCase = dispatchManuallyUseCase;
        this.cancelInterventionUseCase = cancelInterventionUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Propositions du service de décision en attente de validation")
    List<ProposedInterventionResponse> listInterventions(@RequestParam InterventionFilter status) {
        return switch (status) {
            case PROPOSED ->
                listProposedInterventionsUseCase.execute().stream()
                        .map(ProposedInterventionResponse::from)
                        .toList();
        };
    }

    @PostMapping
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Engager des véhicules choisis à la main, sans proposition (UC04)")
    CreatedInterventionResponse dispatchManually(
            @Valid @RequestBody DispatchManuallyRequest request, @AuthenticationPrincipal Jwt token) {
        return new CreatedInterventionResponse(dispatchManuallyUseCase.execute(
                request.incidentId(), request.incidentVersion(), request.vehicleIds(), token.getSubject()));
    }

    @PostMapping("/{interventionId}/validation")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Valider une proposition, telle quelle ou ajustée (UC03)")
    void validateProposal(
            @PathVariable long interventionId,
            @Valid @RequestBody ValidateProposalRequest request,
            @AuthenticationPrincipal Jwt token) {
        validateProposalUseCase.execute(interventionId, request.version(), request.vehicleIds(), token.getSubject());
    }

    @PostMapping("/{interventionId}/rejection")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Refuser une proposition, pour choisir les véhicules à la main (UC03, UC04)")
    void rejectProposal(
            @PathVariable long interventionId,
            @Valid @RequestBody RejectProposalRequest request,
            @AuthenticationPrincipal Jwt token) {
        rejectProposalUseCase.execute(interventionId, request.version(), token.getSubject());
    }

    @PostMapping("/{interventionId}/cancellation")
    @PreAuthorize("hasRole('OPERATOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler une intervention avant l'arrivée des véhicules (RG23)")
    void cancelIntervention(
            @PathVariable long interventionId,
            @Valid @RequestBody CancelInterventionRequest request,
            @AuthenticationPrincipal Jwt token) {
        cancelInterventionUseCase.execute(interventionId, request.version(), token.getSubject());
    }
}
