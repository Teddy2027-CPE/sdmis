package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import org.springframework.stereotype.Repository;

@Repository
class JpaIncidentJournal implements IncidentJournal {

    private final IncidentEventEntityRepository incidentEventEntityRepository;

    JpaIncidentJournal(IncidentEventEntityRepository incidentEventEntityRepository) {
        this.incidentEventEntityRepository = incidentEventEntityRepository;
    }

    @Override
    public void record(IncidentEvent incidentEvent) {
        incidentEventEntityRepository.save(new IncidentEventEntity(incidentEvent));
    }
}
