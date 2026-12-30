package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.backend.radio.service.VehicleOrderService;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SendMissionOrdersUseCase {

    private final SentFrameRepository sentFrameRepository;
    private final VehicleOrderService vehicleOrderService;

    SendMissionOrdersUseCase(SentFrameRepository sentFrameRepository, VehicleOrderService vehicleOrderService) {
        this.sentFrameRepository = sentFrameRepository;
        this.vehicleOrderService = vehicleOrderService;
    }

    @Transactional
    public void execute(long interventionId, Set<Long> vehicleIds) {
        sentFrameRepository
                .findRecipients(interventionId, vehicleIds)
                .forEach(recipient -> vehicleOrderService.send(recipient, recipient.missionOrder()));
    }
}
