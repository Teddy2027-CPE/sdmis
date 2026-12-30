package fr.cpe.sdmis.backend.radio.controller;

import fr.cpe.sdmis.backend.radio.usecase.ListUnansweredOrdersUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vehicle-orders")
@Tag(name = "Interventions")
class VehicleOrderController {

    private final ListUnansweredOrdersUseCase listUnansweredOrdersUseCase;

    VehicleOrderController(ListUnansweredOrdersUseCase listUnansweredOrdersUseCase) {
        this.listUnansweredOrdersUseCase = listUnansweredOrdersUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Véhicules qui n'ont pas répondu à leur dernier ordre radio (RG11)")
    List<UnansweredOrderResponse> listOrders(@RequestParam VehicleOrderFilter status) {
        return switch (status) {
            case FAILED ->
                listUnansweredOrdersUseCase.execute().stream()
                        .map(UnansweredOrderResponse::from)
                        .toList();
        };
    }
}
