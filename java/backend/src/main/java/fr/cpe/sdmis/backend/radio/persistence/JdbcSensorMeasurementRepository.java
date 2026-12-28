package fr.cpe.sdmis.backend.radio.persistence;

import fr.cpe.sdmis.backend.radio.repository.SensorMeasurementRepository;
import fr.cpe.sdmis.common.frame.SensorMeasurement;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcSensorMeasurementRepository implements SensorMeasurementRepository {

    private final JdbcClient jdbcClient;

    JdbcSensorMeasurementRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void save(long vehicleId, SensorMeasurement measurement, Instant recordedAt) {
        declareUnknownSensor(measurement.sensorCode());
        insertUnlessUnchangedForLessThanAMinute(vehicleId, measurement, recordedAt);
        updateCurrentValue(vehicleId, measurement, recordedAt);
    }

    private void declareUnknownSensor(int sensorCode) {
        jdbcClient.sql("""
                        INSERT INTO sensor_code (code, label, declared)
                        VALUES (:sensorCode, '{"fr": "Inconnu", "en": "Unknown"}', false)
                        ON CONFLICT DO NOTHING
                        """).param("sensorCode", sensorCode).update();
    }

    private void insertUnlessUnchangedForLessThanAMinute(
            long vehicleId, SensorMeasurement measurement, Instant recordedAt) {
        jdbcClient
                .sql("""
                        INSERT INTO sensor_measurement (vehicle_id, sensor_code, recorded_at, raw_value)
                        SELECT :vehicleId, :sensorCode, :recordedAt, :rawValue
                         WHERE NOT EXISTS (
                                 SELECT 1 FROM current_sensor_value
                                  WHERE vehicle_id = :vehicleId
                                    AND sensor_code = :sensorCode
                                    AND raw_value = :rawValue)
                            OR NOT EXISTS (
                                 SELECT 1 FROM sensor_measurement
                                  WHERE vehicle_id = :vehicleId
                                    AND sensor_code = :sensorCode
                                    AND recorded_at > CAST(:recordedAt AS timestamptz) - interval '1 minute')
                        ON CONFLICT DO NOTHING
                        """)
                .param("vehicleId", vehicleId)
                .param("sensorCode", measurement.sensorCode())
                .param("recordedAt", Timestamp.from(recordedAt))
                .param("rawValue", measurement.rawValue())
                .update();
    }

    private void updateCurrentValue(long vehicleId, SensorMeasurement measurement, Instant recordedAt) {
        jdbcClient
                .sql("""
                        INSERT INTO current_sensor_value (vehicle_id, sensor_code, raw_value, recorded_at)
                        VALUES (:vehicleId, :sensorCode, :rawValue, :recordedAt)
                        ON CONFLICT (vehicle_id, sensor_code) DO UPDATE
                           SET raw_value = excluded.raw_value, recorded_at = excluded.recorded_at
                         WHERE current_sensor_value.recorded_at < excluded.recorded_at
                        """)
                .param("vehicleId", vehicleId)
                .param("sensorCode", measurement.sensorCode())
                .param("rawValue", measurement.rawValue())
                .param("recordedAt", Timestamp.from(recordedAt))
                .update();
    }
}
