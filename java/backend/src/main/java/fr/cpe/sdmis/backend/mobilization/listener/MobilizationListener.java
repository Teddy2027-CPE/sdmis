package fr.cpe.sdmis.backend.mobilization.listener;

import fr.cpe.sdmis.backend.intervention.model.VehiclesDispatched;
import fr.cpe.sdmis.backend.mobilization.MobilizationProperties;
import fr.cpe.sdmis.backend.mobilization.usecase.AlertCrewsUseCase;
import fr.cpe.sdmis.backend.mobilization.usecase.ExpireAlertsUseCase;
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
    private final ExpireAlertsUseCase expireAlertsUseCase;
    private final MobilizationProperties mobilizationProperties;

    MobilizationListener(
            AlertCrewsUseCase alertCrewsUseCase,
            ReleaseCrewUseCase releaseCrewUseCase,
            ExpireAlertsUseCase expireAlertsUseCase,
            MobilizationProperties mobilizationProperties) {
        this.alertCrewsUseCase = alertCrewsUseCase;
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
    void releaseCrew(VehicleStatusChanged event) {
        switch (event.status()) {
            case AVAILABLE, UNAVAILABLE, RETURNING -> releaseCrewUseCase.execute(event.vehicleId(), event.status());
            case DISPATCHED, EN_ROUTE, ON_SITE -> {}
        }
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    void expireAlerts() {
        expireAlertsUseCase.execute();
    }
}
