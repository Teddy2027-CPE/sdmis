package fr.cpe.sdmis.backend.radio.repository;

import fr.cpe.sdmis.backend.radio.model.ReceivedFrame;

public interface ReceivedFrameRepository {

    boolean saveIfNew(long vehicleId, ReceivedFrame receivedFrame);
}
