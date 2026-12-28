package fr.cpe.sdmis.backend.radio.repository;

import fr.cpe.sdmis.common.frame.SensorMeasurement;
import java.time.Instant;

public interface SensorMeasurementRepository {

    void save(long vehicleId, SensorMeasurement measurement, Instant recordedAt);
}
