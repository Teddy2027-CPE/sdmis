package fr.cpe.sdmis.backend.radio.listener;

import fr.cpe.sdmis.backend.intervention.model.InterventionCancelled;
import fr.cpe.sdmis.backend.intervention.model.VehiclesDispatched;
import fr.cpe.sdmis.backend.radio.usecase.FailOverdueOrdersUseCase;
import fr.cpe.sdmis.backend.radio.usecase.SendCancellationsUseCase;
import fr.cpe.sdmis.backend.radio.usecase.SendMissionOrdersUseCase;
import java.util.concurrent.TimeUnit;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class VehicleOrderListener {

    private final SendMissionOrdersUseCase sendMissionOrdersUseCase;
    private final SendCancellationsUseCase sendCancellationsUseCase;
    private final FailOverdueOrdersUseCase failOverdueOrdersUseCase;

    VehicleOrderListener(
            SendMissionOrdersUseCase sendMissionOrdersUseCase,
            SendCancellationsUseCase sendCancellationsUseCase,
            FailOverdueOrdersUseCase failOverdueOrdersUseCase) {
        this.sendMissionOrdersUseCase = sendMissionOrdersUseCase;
        this.sendCancellationsUseCase = sendCancellationsUseCase;
        this.failOverdueOrdersUseCase = failOverdueOrdersUseCase;
    }

    @EventListener
    void sendMissionOrders(VehiclesDispatched event) {
        sendMissionOrdersUseCase.execute(event.interventionId(), event.vehicleIds());
    }

    @EventListener
    void sendCancellations(InterventionCancelled event) {
        sendCancellationsUseCase.execute(event.interventionId(), event.vehicleIds());
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
    void failOverdueOrders() {
        failOverdueOrdersUseCase.execute();
    }
}
