package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.usecase.ListProposedInterventionsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/interventions")
@Tag(name = "Interventions")
class InterventionController {

    private final ListProposedInterventionsUseCase listProposedInterventionsUseCase;

    InterventionController(ListProposedInterventionsUseCase listProposedInterventionsUseCase) {
        this.listProposedInterventionsUseCase = listProposedInterventionsUseCase;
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
}
