package fr.cpe.sdmis.backend.firefighter.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetMyProfileUseCase {

    private final FirefighterRepository firefighterRepository;

    GetMyProfileUseCase(FirefighterRepository firefighterRepository) {
        this.firefighterRepository = firefighterRepository;
    }

    @Transactional(readOnly = true)
    public Firefighter execute(String keycloakSubject) {
        return firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
    }
}
