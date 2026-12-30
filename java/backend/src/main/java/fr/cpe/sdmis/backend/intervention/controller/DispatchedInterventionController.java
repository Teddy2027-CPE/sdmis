package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.usecase.ListDispatchedInterventionsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dispatched-interventions")
@Tag(name = "Interventions")
class DispatchedInterventionController {

    private final ListDispatchedInterventionsUseCase listDispatchedInterventionsUseCase;

    DispatchedInterventionController(ListDispatchedInterventionsUseCase listDispatchedInterventionsUseCase) {
        this.listDispatchedInterventionsUseCase = listDispatchedInterventionsUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(
            summary = "Interventions validées des incidents ouverts, avec le parcours de chaque véhicule (UC02, UC06)")
    List<DispatchedInterventionResponse> listDispatchedInterventions() {
        return listDispatchedInterventionsUseCase.execute().stream()
                .map(DispatchedInterventionResponse::from)
                .toList();
    }
}
