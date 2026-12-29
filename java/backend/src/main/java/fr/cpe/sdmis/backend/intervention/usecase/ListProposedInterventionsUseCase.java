package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListProposedInterventionsUseCase {

    private final InterventionRepository interventionRepository;

    ListProposedInterventionsUseCase(InterventionRepository interventionRepository) {
        this.interventionRepository = interventionRepository;
    }

    @Transactional(readOnly = true)
    public List<ProposedIntervention> execute() {
        return interventionRepository.findAllProposed();
    }
}
