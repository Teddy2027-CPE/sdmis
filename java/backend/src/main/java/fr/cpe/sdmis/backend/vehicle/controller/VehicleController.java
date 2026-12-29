package fr.cpe.sdmis.backend.vehicle.controller;

import fr.cpe.sdmis.backend.vehicle.usecase.ListVehiclesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vehicles")
@Tag(name = "Véhicules")
class VehicleController {

    private final ListVehiclesUseCase listVehiclesUseCase;

    VehicleController(ListVehiclesUseCase listVehiclesUseCase) {
        this.listVehiclesUseCase = listVehiclesUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Véhicules en service, avec leur statut et leur dernière position")
    List<VehicleResponse> listVehicles() {
        return listVehiclesUseCase.execute().stream().map(VehicleResponse::from).toList();
    }
}
