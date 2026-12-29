package fr.cpe.sdmis.backend.radio.repository;

import fr.cpe.sdmis.backend.radio.model.RadioVehicle;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.time.Instant;
import java.util.Optional;

public interface RadioVehicleRepository {

    Optional<RadioVehicle> findAndLockByRadioId(int radioId);

    boolean savePositionAndCheckIsLatest(RadioVehicle vehicle, PositionData position, Instant recordedAt);

    boolean saveLastStatusTimeUnlessOlder(long vehicleId, Instant recordedAt);

    Optional<Integer> updateStatusAndGetNewVersion(long vehicleId, VehicleStatus status);
}
