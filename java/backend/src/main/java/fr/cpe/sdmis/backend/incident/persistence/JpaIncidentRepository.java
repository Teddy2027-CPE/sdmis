package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class JpaIncidentRepository implements IncidentRepository {

    private static final List<IncidentStatus> OPEN_STATUSES = Arrays.stream(IncidentStatus.values())
            .filter(IncidentStatus::isOpen)
            .toList();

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
}
