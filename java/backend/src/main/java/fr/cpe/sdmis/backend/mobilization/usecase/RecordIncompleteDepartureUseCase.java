package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.mobilization.MobilizationProperties;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RecordIncompleteDepartureUseCase {

    private final CrewRepository crewRepository;
    private final CrewAlertService crewAlertService;
    private final MobilizationProperties mobilizationProperties;
    private final Clock clock;

    RecordIncompleteDepartureUseCase(
            CrewRepository crewRepository,
            CrewAlertService crewAlertService,
            MobilizationProperties mobilizationProperties,
            Clock clock) {
        this.crewRepository = crewRepository;
        this.crewAlertService = crewAlertService;
        this.mobilizationProperties = mobilizationProperties;
        this.clock = clock;
    }

    @Transactional
    public void execute(long vehicleId) {
        if (!mobilizationProperties.enabled()) {
            return;
        }
        crewRepository.findAllActive().stream()
                .filter(crew -> crew.vehicleId() == vehicleId && !crew.complete())
                .forEach(crew ->
                        crewAlertService.record(crew, IncidentEventType.CREW_INCOMPLETE_AT_DEPARTURE, clock.instant()));
    }
}
