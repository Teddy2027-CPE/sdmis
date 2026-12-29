package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.backend.account.model.AccountNotProvisionedException;
import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentType;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import fr.cpe.sdmis.backend.incident.model.UnknownIncidentTypeException;
import fr.cpe.sdmis.backend.incident.repository.DecisionNotifier;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.incident.repository.IncidentTypeRepository;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReportIncidentUseCase {

    private final AccountRepository accountRepository;
    private final IncidentTypeRepository incidentTypeRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentJournal incidentJournal;
    private final DecisionNotifier decisionNotifier;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    ReportIncidentUseCase(
            AccountRepository accountRepository,
            IncidentTypeRepository incidentTypeRepository,
            IncidentRepository incidentRepository,
            IncidentJournal incidentJournal,
            DecisionNotifier decisionNotifier,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.incidentTypeRepository = incidentTypeRepository;
        this.incidentRepository = incidentRepository;
        this.incidentJournal = incidentJournal;
        this.decisionNotifier = decisionNotifier;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public Incident execute(IncidentReport incidentReport, String keycloakSubject) {
        long reporterId = accountRepository
                .findActiveIdByKeycloakSubject(keycloakSubject)
                .orElseThrow(AccountNotProvisionedException::new);
        IncidentType type = incidentTypeRepository
                .findReportableByCode(incidentReport.typeCode())
                .orElseThrow(() -> new UnknownIncidentTypeException(incidentReport.typeCode()));

        Incident incident = incidentRepository.save(new NewIncident(
                type,
                incidentReport.severity(),
                incidentReport.position(),
                incidentReport.address(),
                incidentReport.description(),
                reporterId,
                clock.instant()));
        incidentJournal.record(IncidentEvent.reported(incident, reporterId));
        decisionNotifier.requestProposal(incident.id());
        eventPublisher.publishEvent(new IncidentChanged(incident.id()));
        return incident;
    }
}
