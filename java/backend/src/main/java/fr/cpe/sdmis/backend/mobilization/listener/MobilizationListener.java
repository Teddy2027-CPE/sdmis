package fr.cpe.sdmis.backend.mobilization.listener;

import fr.cpe.sdmis.backend.intervention.model.VehiclesDispatched;
import fr.cpe.sdmis.backend.mobilization.MobilizationProperties;
import fr.cpe.sdmis.backend.mobilization.usecase.AlertCrewsUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ExpireAlertsUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.RecordIncompleteDepartureUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ReleaseCrewUseCase;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import java.util.concurrent.TimeUnit;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class MobilizationListener {

    private final AlertCrewsUseCase alertCrewsUseCase;
    private final ReleaseCrewUseCase releaseCrewUseCase;
    private final RecordIncompleteDepartureUseCase recordIncompleteDepartureUseCase;
    private final ExpireAlertsUseCase expireAlertsUseCase;
    private final MobilizationProperties mobilizationProperties;

    MobilizationListener(
            AlertCrewsUseCase alertCrewsUseCase,
            ReleaseCrewUseCase releaseCrewUseCase,
            RecordIncompleteDepartureUseCase recordIncompleteDepartureUseCase,
            ExpireAlertsUseCase expireAlertsUseCase,
            MobilizationProperties mobilizationProperties) {
        this.alertCrewsUseCase = alertCrewsUseCase;
        this.recordIncompleteDepartureUseCase = recordIncompleteDepartureUseCase;
        this.releaseCrewUseCase = releaseCrewUseCase;
        this.expireAlertsUseCase = expireAlertsUseCase;
        this.mobilizationProperties = mobilizationProperties;
    }

    @EventListener
    void alertCrews(VehiclesDispatched event) {
        if (mobilizationProperties.enabled()) {
            alertCrewsUseCase.execute(event.interventionId(), event.vehicleIds());
        }
    }

    @EventListener
    void followVehicle(VehicleStatusChanged event) {
        switch (event.status()) {
            case AVAILABLE, UNAVAILABLE, RETURNING -> releaseCrewUseCase.execute(event.vehicleId(), event.status());
            case EN_ROUTE -> recordIncompleteDepartureUseCase.execute(event.vehicleId());
            case DISPATCHED, ON_SITE -> {}
        }
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    void expireAlerts() {
        expireAlertsUseCase.execute();
    }
}
