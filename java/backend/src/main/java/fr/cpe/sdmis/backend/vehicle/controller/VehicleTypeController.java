package fr.cpe.sdmis.backend.vehicle.controller;

import fr.cpe.sdmis.backend.shared.web.ReferenceResponse;
import fr.cpe.sdmis.backend.vehicle.usecase.ListVehicleTypesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vehicle-types")
@Tag(name = "Véhicules")
class VehicleTypeController {

    private final ListVehicleTypesUseCase listVehicleTypesUseCase;

    VehicleTypeController(ListVehicleTypesUseCase listVehicleTypesUseCase) {
        this.listVehicleTypesUseCase = listVehicleTypesUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR', 'FIREFIGHTER')")
    @Operation(summary = "Types de véhicules actifs")
    List<ReferenceResponse> listVehicleTypes(Locale language) {
        return listVehicleTypesUseCase.execute().stream()
                .map(vehicleType -> ReferenceResponse.translatedFrom(vehicleType.code(), vehicleType.label(), language))
                .toList();
    }
}
