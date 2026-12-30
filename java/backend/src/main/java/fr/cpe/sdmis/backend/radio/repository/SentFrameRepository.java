package fr.cpe.sdmis.backend.radio.repository;

import fr.cpe.sdmis.backend.radio.model.FrameReady;
import fr.cpe.sdmis.backend.radio.model.OrderRecipient;
import fr.cpe.sdmis.backend.radio.model.UnansweredOrder;
import fr.cpe.sdmis.backend.radio.model.VehicleOrder;
import fr.cpe.sdmis.common.frame.Frame;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SentFrameRepository {

    int takeNextSequence(long vehicleId);

    List<OrderRecipient> findRecipients(long interventionId, Set<Long> vehicleIds);

    long save(OrderRecipient recipient, Frame frame, byte[] content, Instant deadline);

    List<FrameReady> findAllUnanswered();

    void markSent(long frameId, Instant sentAt);

    void recordEmissionCount(long frameId, int emissionCount);

    Optional<VehicleOrder> findBySequence(long vehicleId, int sequence);

    boolean acknowledge(VehicleOrder order, Instant acknowledgedAt);

    List<VehicleOrder> findAndLockOverdue(Instant now);

    Optional<VehicleOrder> findAndLock(long frameId);

    boolean failIfUnanswered(long frameId);

    List<Long> withdrawMissionOrders(long interventionId);

    List<UnansweredOrder> findLastOrdersFailed();
}
