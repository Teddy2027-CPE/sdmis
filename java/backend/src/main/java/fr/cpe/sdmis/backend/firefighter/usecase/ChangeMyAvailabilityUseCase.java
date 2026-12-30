package fr.cpe.sdmis.backend.firefighter.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.model.StaleFirefighterException;
import fr.cpe.sdmis.backend.firefighter.model.StatusLockedException;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ChangeMyAvailabilityUseCase {

    private final FirefighterRepository firefighterRepository;
    private final Clock clock;

    ChangeMyAvailabilityUseCase(FirefighterRepository firefighterRepository, Clock clock) {
        this.firefighterRepository = firefighterRepository;
        this.clock = clock;
    }

    @Transactional
    public Firefighter execute(String keycloakSubject, boolean available, int expectedVersion) {
        Firefighter firefighter = firefighterRepository
                .findAndLockActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        FirefighterStatus requestedStatus = available ? FirefighterStatus.AVAILABLE : FirefighterStatus.UNAVAILABLE;
        if (firefighter.status() == requestedStatus) {
            return firefighter;
        }
        if (!firefighter.status().isEditable()) {
            throw new StatusLockedException();
        }
        if (firefighter.version() != expectedVersion) {
            throw new StaleFirefighterException();
        }
        firefighterRepository.changeStatus(firefighter.id(), requestedStatus, clock.instant());
        return firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
    }
}
