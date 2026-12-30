package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.mobilization.MobilizationProperties;
import fr.cpe.sdmis.backend.mobilization.model.CrewDetails;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListCrewsUseCase {

    private final CrewRepository crewRepository;
    private final MobilizationProperties mobilizationProperties;

    ListCrewsUseCase(CrewRepository crewRepository, MobilizationProperties mobilizationProperties) {
        this.crewRepository = crewRepository;
        this.mobilizationProperties = mobilizationProperties;
    }

    @Transactional(readOnly = true)
    public List<CrewDetails> execute() {
        if (!mobilizationProperties.enabled()) {
            return List.of();
        }
        return crewRepository.findAllActive().stream()
                .map(crew -> new CrewDetails(crew, crewRepository.findMembers(crew.assignmentId())))
                .toList();
    }
}
