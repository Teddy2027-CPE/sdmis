package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.backend.radio.service.VehicleOrderService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RecordEmissionResultUseCase {

    private final SentFrameRepository sentFrameRepository;
    private final VehicleOrderService vehicleOrderService;

    RecordEmissionResultUseCase(SentFrameRepository sentFrameRepository, VehicleOrderService vehicleOrderService) {
        this.sentFrameRepository = sentFrameRepository;
        this.vehicleOrderService = vehicleOrderService;
    }

    @Transactional
    public void execute(long frameId, int emissionCount, boolean abandoned) {
        sentFrameRepository.findAndLock(frameId).ifPresent(order -> {
            sentFrameRepository.recordEmissionCount(frameId, emissionCount);
            if (abandoned) {
                vehicleOrderService.failIfUnanswered(order);
            }
        });
    }
}
