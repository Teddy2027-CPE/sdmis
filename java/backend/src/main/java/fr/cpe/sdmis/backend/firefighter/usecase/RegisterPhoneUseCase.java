package fr.cpe.sdmis.backend.firefighter.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.model.Phone;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.firefighter.repository.PhoneRepository;
import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RegisterPhoneUseCase {

    private final FirefighterRepository firefighterRepository;
    private final PhoneRepository phoneRepository;
    private final Clock clock;

    RegisterPhoneUseCase(FirefighterRepository firefighterRepository, PhoneRepository phoneRepository, Clock clock) {
        this.firefighterRepository = firefighterRepository;
        this.phoneRepository = phoneRepository;
        this.clock = clock;
    }

    @Transactional
    public Phone execute(String keycloakSubject, String token, MobilePlatform platform) {
        Firefighter firefighter = firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        return phoneRepository.register(firefighter.id(), token, platform, clock.instant());
    }
}
