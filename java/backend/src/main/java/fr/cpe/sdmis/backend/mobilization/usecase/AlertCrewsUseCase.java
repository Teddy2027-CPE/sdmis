package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AlertCrewsUseCase {

    private final CrewRepository crewRepository;
    private final CrewAlertService crewAlertService;
    private final Clock clock;

    AlertCrewsUseCase(CrewRepository crewRepository, CrewAlertService crewAlertService, Clock clock) {
        this.crewRepository = crewRepository;
        this.crewAlertService = crewAlertService;
        this.clock = clock;
    }

    @Transactional
    public void execute(long interventionId, Set<Long> vehicleIds) {
        Instant now = clock.instant();
        for (VehicleCrew crew : crewRepository.findActive(interventionId, vehicleIds)) {
            crewAlertService.alertMissingFirefighters(crew, now);
        }
    }
}
