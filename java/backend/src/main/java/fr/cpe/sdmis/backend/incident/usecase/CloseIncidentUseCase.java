package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentChangedException;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CloseIncidentUseCase {

    private final AccountRepository accountRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    CloseIncidentUseCase(
            AccountRepository accountRepository,
            IncidentRepository incidentRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.incidentRepository = incidentRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void execute(long incidentId, int expectedVersion, String closingNote, String keycloakSubject) {
        long operatorId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        if (incidentRepository.findById(incidentId).isEmpty()) {
            throw new IncidentNotFoundException();
        }
        Instant now = clock.instant();
        if (!incidentRepository.close(incidentId, expectedVersion, closingNote, operatorId, now)) {
            throw new IncidentChangedException();
        }
        incidentJournal.record(IncidentEvent.ofIncident(incidentId, IncidentEventType.INCIDENT_CLOSED, now, Map.of())
                .decidedBy(operatorId));
        eventPublisher.publishEvent(new IncidentChanged(incidentId));
    }
}
