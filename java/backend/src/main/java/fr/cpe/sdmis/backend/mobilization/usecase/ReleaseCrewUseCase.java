package fr.cpe.sdmis.backend.mobilization.usecase;

import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import fr.cpe.sdmis.backend.mobilization.service.CrewAlertService;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReleaseCrewUseCase {

    private final InterventionRepository interventionRepository;
    private final AlertRepository alertRepository;
    private final CrewRepository crewRepository;
    private final FirefighterRepository firefighterRepository;
    private final CrewAlertService crewAlertService;
    private final Clock clock;

    ReleaseCrewUseCase(
            InterventionRepository interventionRepository,
            AlertRepository alertRepository,
            CrewRepository crewRepository,
            FirefighterRepository firefighterRepository,
            CrewAlertService crewAlertService,
            Clock clock) {
        this.interventionRepository = interventionRepository;
        this.alertRepository = alertRepository;
        this.crewRepository = crewRepository;
        this.firefighterRepository = firefighterRepository;
        this.crewAlertService = crewAlertService;
        this.clock = clock;
    }

    @Transactional
    public void execute(long vehicleId, VehicleStatus vehicleStatus) {
        Instant now = clock.instant();
        for (VehicleCrew crew : crewRepository.findStillMobilized(vehicleId)) {
            interventionRepository.lockIfExists(crew.interventionId());
            alertRepository
                    .cancelPending(crew.assignmentId())
                    .forEach(alert -> firefighterRepository.changeStatus(
                            alert.firefighterId(), FirefighterStatus.AVAILABLE, now));
            if (vehicleStatus != VehicleStatus.RETURNING) {
                crewRepository.release(crew.assignmentId(), now);
            }
            crewAlertService.announceChange(crew);
        }
    }
}
