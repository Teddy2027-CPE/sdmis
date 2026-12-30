package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListMyAlertsUseCase {

    private static final int MAXIMUM_ALERT_COUNT = 50;

    private final FirefighterRepository firefighterRepository;
    private final AlertRepository alertRepository;

    ListMyAlertsUseCase(FirefighterRepository firefighterRepository, AlertRepository alertRepository) {
        this.firefighterRepository = firefighterRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public List<ReceivedAlert> execute(String keycloakSubject, Optional<AlertStatus> status) {
        Firefighter firefighter = firefighterRepository
                .findActiveByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        return alertRepository.findLatest(firefighter.id(), status, MAXIMUM_ALERT_COUNT);
    }
}
