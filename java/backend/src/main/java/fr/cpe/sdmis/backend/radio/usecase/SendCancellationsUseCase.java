package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.model.FrameObsolete;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.backend.radio.service.VehicleOrderService;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SendCancellationsUseCase {

    private final SentFrameRepository sentFrameRepository;
    private final VehicleOrderService vehicleOrderService;
    private final ApplicationEventPublisher eventPublisher;

    SendCancellationsUseCase(
            SentFrameRepository sentFrameRepository,
            VehicleOrderService vehicleOrderService,
            ApplicationEventPublisher eventPublisher) {
        this.sentFrameRepository = sentFrameRepository;
        this.vehicleOrderService = vehicleOrderService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void execute(long interventionId, Set<Long> vehicleIds) {
        sentFrameRepository
                .withdrawMissionOrders(interventionId)
                .forEach(frameId -> eventPublisher.publishEvent(new FrameObsolete(frameId)));
        sentFrameRepository
                .findRecipients(interventionId, vehicleIds)
                .forEach(recipient -> vehicleOrderService.send(recipient, recipient.cancellation()));
    }
}
