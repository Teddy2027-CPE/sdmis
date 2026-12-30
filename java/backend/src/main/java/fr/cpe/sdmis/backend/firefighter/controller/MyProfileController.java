package fr.cpe.sdmis.backend.firefighter.controller;

import fr.cpe.sdmis.backend.firefighter.usecase.ChangeMyAvailabilityUseCase;
import fr.cpe.sdmis.backend.firefighter.usecase.ForgetPhoneUseCase;
import fr.cpe.sdmis.backend.firefighter.usecase.GetMyProfileUseCase;
import fr.cpe.sdmis.backend.firefighter.usecase.RegisterPhoneUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
@Tag(name = "Pompier")
class MyProfileController {

    private final GetMyProfileUseCase getMyProfileUseCase;
    private final ChangeMyAvailabilityUseCase changeMyAvailabilityUseCase;
    private final RegisterPhoneUseCase registerPhoneUseCase;
    private final ForgetPhoneUseCase forgetPhoneUseCase;

    MyProfileController(
            GetMyProfileUseCase getMyProfileUseCase,
            ChangeMyAvailabilityUseCase changeMyAvailabilityUseCase,
            RegisterPhoneUseCase registerPhoneUseCase,
            ForgetPhoneUseCase forgetPhoneUseCase) {
        this.getMyProfileUseCase = getMyProfileUseCase;
        this.changeMyAvailabilityUseCase = changeMyAvailabilityUseCase;
        this.registerPhoneUseCase = registerPhoneUseCase;
        this.forgetPhoneUseCase = forgetPhoneUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Profil et état du pompier connecté")
    ProfileResponse getMyProfile(@AuthenticationPrincipal Jwt token) {
        return ProfileResponse.from(getMyProfileUseCase.execute(token.getSubject()));
    }

    @PutMapping("/availability")
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Se déclarer disponible ou indisponible (UC08)")
    ProfileResponse changeMyAvailability(
            @Valid @RequestBody ChangeAvailabilityRequest request, @AuthenticationPrincipal Jwt token) {
        return ProfileResponse.from(
                changeMyAvailabilityUseCase.execute(token.getSubject(), request.available(), request.version()));
    }

    @PostMapping("/fcm-tokens")
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @Operation(summary = "Enregistrer ce téléphone pour les notifications")
    PhoneResponse registerPhone(
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @Valid @RequestBody RegisterPhoneRequest request,
            @AuthenticationPrincipal Jwt token) {
        return PhoneResponse.from(
                registerPhoneUseCase.execute(token.getSubject(), request.token(), request.platform()));
    }

    @DeleteMapping("/fcm-tokens/{tokenId}")
    @PreAuthorize("hasRole('FIREFIGHTER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ne plus recevoir de notification sur ce téléphone")
    void forgetPhone(@PathVariable long tokenId, @AuthenticationPrincipal Jwt token) {
        forgetPhoneUseCase.execute(token.getSubject(), tokenId);
    }
}
