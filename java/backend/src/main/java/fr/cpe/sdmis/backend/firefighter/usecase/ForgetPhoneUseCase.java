package fr.cpe.sdmis.backend.firefighter.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.firefighter.repository.PhoneRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ForgetPhoneUseCase {

    private final FirefighterRepository firefighterRepository;
    private final PhoneRepository phoneRepository;

    ForgetPhoneUseCase(FirefighterRepository firefighterRepository, PhoneRepository phoneRepository) {
        this.firefighterRepository = firefighterRepository;
        this.phoneRepository = phoneRepository;
    }

    @Transactional
    public void execute(String keycloakSubject, long phoneId) {
        Firefighter firefighter = firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        phoneRepository.forget(firefighter.id(), phoneId);
    }
}
