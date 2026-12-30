package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class JpaIncidentRepository implements IncidentRepository {

    private static final List<IncidentStatus> OPEN_STATUSES = Arrays.stream(IncidentStatus.values())
            .filter(IncidentStatus::isOpen)
            .toList();

    private static final List<IncidentStatus> STATUSES_BEFORE_TREATMENT =
            List.of(IncidentStatus.REPORTED, IncidentStatus.AWAITING_VALIDATION);

    private final IncidentEntityRepository incidentEntityRepository;
    private final IncidentTypeEntityRepository incidentTypeEntityRepository;

    JpaIncidentRepository(
            IncidentEntityRepository incidentEntityRepository,
            IncidentTypeEntityRepository incidentTypeEntityRepository) {
        this.incidentEntityRepository = incidentEntityRepository;
        this.incidentTypeEntityRepository = incidentTypeEntityRepository;
    }

    @Override
    public Incident save(NewIncident newIncident) {
        IncidentTypeEntity type =
                incidentTypeEntityRepository.getReferenceById(newIncident.type().id());
        return incidentEntityRepository
                .save(new IncidentEntity(newIncident, type))
                .toModel();
    }

    @Override
    public Optional<Incident> findById(long incidentId) {
        return incidentEntityRepository.findById(incidentId).map(IncidentEntity::toModel);
    }

    @Override
    public List<Incident> findAllOpen() {
        return incidentEntityRepository.findByStatusInOrderByReportedAtDescIdDesc(OPEN_STATUSES).stream()
                .map(IncidentEntity::toModel)
                .toList();
    }

    @Override
    public boolean startTreatment(long incidentId, int expectedVersion) {
        return incidentEntityRepository.changeStatus(
                        incidentId, expectedVersion, STATUSES_BEFORE_TREATMENT, IncidentStatus.IN_PROGRESS)
                == 1;
    }

    @Override
    public Optional<IncidentStatus> endTreatmentIfNothingIsPending(long incidentId) {
        incidentEntityRepository.lock(incidentId);
        if (incidentEntityRepository.endTreatmentIfNothingIsPending(incidentId) == 0) {
            return Optional.empty();
        }
        return findById(incidentId).map(Incident::status);
    }

    @Override
    public boolean close(long incidentId, int expectedVersion, String closingNote, long operatorId, Instant closedAt) {
        return incidentEntityRepository.close(incidentId, expectedVersion, closingNote, operatorId, closedAt) == 1;
    }

    @Override
    public boolean cancel(long incidentId, int expectedVersion, String reason) {
        return incidentEntityRepository.cancel(incidentId, expectedVersion, reason) == 1;
    }
}
