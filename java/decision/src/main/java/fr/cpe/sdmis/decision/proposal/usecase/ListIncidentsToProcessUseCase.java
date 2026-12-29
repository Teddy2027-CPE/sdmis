package fr.cpe.sdmis.decision.proposal.usecase;

import fr.cpe.sdmis.decision.proposal.repository.IncidentRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListIncidentsToProcessUseCase {

    private final IncidentRepository incidentRepository;

    ListIncidentsToProcessUseCase(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public List<Long> execute() {
        return incidentRepository.findIdsToProcess();
    }
}
