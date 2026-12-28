package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class GetIncidentUseCase {

    private final IncidentRepository incidentRepository;

    GetIncidentUseCase(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public Incident execute(long incidentId) {
        return incidentRepository.findById(incidentId).orElseThrow(IncidentNotFoundException::new);
    }
}
