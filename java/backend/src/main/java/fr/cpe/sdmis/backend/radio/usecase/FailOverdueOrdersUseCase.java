package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.backend.radio.service.VehicleOrderService;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class FailOverdueOrdersUseCase {

    private final SentFrameRepository sentFrameRepository;
    private final VehicleOrderService vehicleOrderService;
    private final Clock clock;

    FailOverdueOrdersUseCase(
            SentFrameRepository sentFrameRepository, VehicleOrderService vehicleOrderService, Clock clock) {
        this.sentFrameRepository = sentFrameRepository;
        this.vehicleOrderService = vehicleOrderService;
        this.clock = clock;
    }

    @Transactional
    public void execute() {
        sentFrameRepository.findAndLockOverdue(clock.instant()).forEach(vehicleOrderService::failIfUnanswered);
    }
}
