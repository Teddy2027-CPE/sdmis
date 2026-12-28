package fr.cpe.sdmis.backend.incident.usecase;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import fr.cpe.sdmis.backend.incident.repository.IncidentTypeRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListIncidentTypesUseCase {

    private final IncidentTypeRepository incidentTypeRepository;

    ListIncidentTypesUseCase(IncidentTypeRepository incidentTypeRepository) {
        this.incidentTypeRepository = incidentTypeRepository;
    }

    @Transactional(readOnly = true)
    public List<IncidentType> execute() {
        return incidentTypeRepository.findAllReportable();
    }
}
