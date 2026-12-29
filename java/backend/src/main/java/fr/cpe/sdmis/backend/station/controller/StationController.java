package fr.cpe.sdmis.backend.station.controller;

import fr.cpe.sdmis.backend.station.usecase.ListStationsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stations")
@Tag(name = "Casernes")
class StationController {

    private final ListStationsUseCase listStationsUseCase;

    StationController(ListStationsUseCase listStationsUseCase) {
        this.listStationsUseCase = listStationsUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OPERATOR', 'ADMINISTRATOR')")
    @Operation(summary = "Casernes actives, par ordre alphabétique")
    List<StationResponse> listStations() {
        return listStationsUseCase.execute().stream().map(StationResponse::from).toList();
    }
}
