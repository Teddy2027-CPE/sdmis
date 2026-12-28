package fr.cpe.sdmis.backend.radio.controller;

import fr.cpe.sdmis.backend.radio.usecase.ReceiveFrameUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/gateway/frames")
@Tag(name = "Passerelle")
class GatewayFrameController {

    private final ReceiveFrameUseCase receiveFrameUseCase;

    GatewayFrameController(ReceiveFrameUseCase receiveFrameUseCase) {
        this.receiveFrameUseCase = receiveFrameUseCase;
    }

    @PostMapping
    @PreAuthorize("hasRole('GATEWAY')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Transmettre une trame reçue par radio")
    void submitFrame(@Valid @RequestBody ReceivedFrameRequest request) {
        receiveFrameUseCase.execute(request.frame(), request.receivedAt());
    }
}
