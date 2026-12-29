package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListOpenIncidentsUseCase {

    private final IncidentRepository incidentRepository;

    ListOpenIncidentsUseCase(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public List<Incident> execute() {
        return incidentRepository.findAllOpen();
    }
}
