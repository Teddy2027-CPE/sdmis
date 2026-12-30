package fr.cpe.sdmis.backend.mobilization.controller;

import fr.cpe.sdmis.backend.mobilization.usecase.GetMyAlertUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ListMyAlertsUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.RespondToAlertUseCase;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/alerts")
@Tag(name = "Alertes")
class MyAlertController {

    private final ListMyAlertsUseCase listMyAlertsUseCase;
    private final GetMyAlertUseCase getMyAlertUseCase;
    private final RespondToAlertUseCase respondToAlertUseCase;

    MyAlertController(
            ListMyAlertsUseCase listMyAlertsUseCase,
            GetMyAlertUseCase getMyAlertUseCase,
            RespondToAlertUseCase respondToAlertUseCase) {
        this.listMyAlertsUseCase = listMyAlertsUseCase;
        this.getMyAlertUseCase = getMyAlertUseCase;
        this.respondToAlertUseCase = respondToAlertUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Mes alertes, de la plus récente à la plus ancienne")
    List<AlertResponse> listMyAlerts(
            @RequestParam Optional<AlertStatus> status, @AuthenticationPrincipal Jwt token, Locale language) {
        return listMyAlertsUseCase.execute(token.getSubject(), status).stream()
                .map(alert -> AlertResponse.from(alert, language))
                .toList();
    }

    @GetMapping("/{alertId}")
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Détail d'une alerte")
    AlertResponse getMyAlert(@PathVariable long alertId, @AuthenticationPrincipal Jwt token, Locale language) {
        return AlertResponse.from(getMyAlertUseCase.execute(token.getSubject(), alertId), language);
    }

    @PostMapping("/{alertId}/response")
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Accepter ou refuser une alerte (UC07)")
    AlertResponse respondToAlert(
            @PathVariable long alertId,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody RespondToAlertRequest request,
            @AuthenticationPrincipal Jwt token,
            Locale language) {
        boolean accepted = request.response() == AlertDecision.ACCEPTED;
        return AlertResponse.from(respondToAlertUseCase.execute(token.getSubject(), alertId, accepted), language);
    }
}
