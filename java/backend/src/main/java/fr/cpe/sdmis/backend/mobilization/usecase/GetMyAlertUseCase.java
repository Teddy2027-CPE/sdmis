package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.mobilization.model.AlertNotFoundException;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetMyAlertUseCase {

    private final FirefighterRepository firefighterRepository;
    private final AlertRepository alertRepository;

    GetMyAlertUseCase(FirefighterRepository firefighterRepository, AlertRepository alertRepository) {
        this.firefighterRepository = firefighterRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public ReceivedAlert execute(String keycloakSubject, long alertId) {
        Firefighter firefighter = firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        return alertRepository.findReceived(firefighter.id(), alertId).orElseThrow(AlertNotFoundException::new);
    }
}
