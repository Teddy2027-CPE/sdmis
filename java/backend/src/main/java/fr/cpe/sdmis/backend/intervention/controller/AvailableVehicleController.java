package fr.cpe.sdmis.backend.intervention.controller;

import fr.cpe.sdmis.backend.intervention.usecase.ListAvailableVehiclesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/incidents/{incidentId}/available-vehicles")
@Tag(name = "Interventions")
class AvailableVehicleController {

    private final ListAvailableVehiclesUseCase listAvailableVehiclesUseCase;

    AvailableVehicleController(ListAvailableVehiclesUseCase listAvailableVehiclesUseCase) {
        this.listAvailableVehiclesUseCase = listAvailableVehiclesUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('OPERATOR')")
    @Operation(
            summary =
                    "Véhicules disponibles : d'abord les types prévus pour l'incident, puis du plus proche au plus loin")
    List<AvailableVehicleResponse> listAvailableVehicles(@PathVariable long incidentId) {
        return listAvailableVehiclesUseCase.execute(incidentId).stream()
                .map(AvailableVehicleResponse::from)
                .toList();
    }
}
