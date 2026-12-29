package fr.cpe.sdmis.backend.radio.persistence;

import fr.cpe.sdmis.backend.radio.model.RadioVehicle;
import fr.cpe.sdmis.backend.radio.repository.RadioVehicleRepository;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcRadioVehicleRepository implements RadioVehicleRepository {

    private final JdbcClient jdbcClient;

    JdbcRadioVehicleRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<RadioVehicle> findAndLockByRadioId(int radioId) {
        return lockRadioState(radioId).map(this::findById);
    }

    @Override
    public boolean savePositionAndCheckIsLatest(RadioVehicle vehicle, PositionData position, Instant recordedAt) {
        insertPosition(vehicle, position, recordedAt);
        return updateLastPosition(vehicle.id(), position, recordedAt);
    }

    @Override
    public boolean saveLastStatusTimeUnlessOlder(long vehicleId, Instant recordedAt) {
        int updatedRowCount = jdbcClient
                .sql("""
                        UPDATE vehicle_radio_state
                           SET last_status_at = :recordedAt
                         WHERE vehicle_id = :vehicleId
                           AND (last_status_at IS NULL OR last_status_at <= :recordedAt)
                        """)
                .param("recordedAt", Timestamp.from(recordedAt))
                .param("vehicleId", vehicleId)
                .update();
        return updatedRowCount == 1;
    }

    @Override
    public Optional<Integer> updateStatusAndGetNewVersion(long vehicleId, VehicleStatus status) {
        return jdbcClient
                .sql("""
                        UPDATE vehicle
                           SET status = :status, version = version + 1
                         WHERE id = :vehicleId AND status <> :status
                        RETURNING version
                        """)
                .param("status", status.name())
                .param("vehicleId", vehicleId)
                .query(Integer.class)
                .optional();
    }

    private Optional<Long> lockRadioState(int radioId) {
        return jdbcClient.sql("""
                        SELECT vehicle_radio_state.vehicle_id
                          FROM vehicle_radio_state
                          JOIN vehicle ON vehicle.id = vehicle_radio_state.vehicle_id
                         WHERE vehicle.radio_id = :radioId
                           FOR UPDATE OF vehicle_radio_state
                        """).param("radioId", radioId).query(Long.class).optional();
    }

    private RadioVehicle findById(long vehicleId) {
        return jdbcClient
                .sql("SELECT id, radio_id, status FROM vehicle WHERE id = :vehicleId")
                .param("vehicleId", vehicleId)
                .query((resultSet, rowNumber) -> new RadioVehicle(
                        resultSet.getLong("id"),
                        resultSet.getInt("radio_id"),
                        VehicleStatus.valueOf(resultSet.getString("status"))))
                .single();
    }

    private void insertPosition(RadioVehicle vehicle, PositionData position, Instant recordedAt) {
        jdbcClient
                .sql("""
                        INSERT INTO vehicle_position
                          (vehicle_id, recorded_at, position, speed_kmh, heading_deg, during_intervention)
                        VALUES
                          (:vehicleId, :recordedAt, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326),
                           :speedKmh, :headingDeg, :duringIntervention)
                        ON CONFLICT DO NOTHING
                        """)
                .param("vehicleId", vehicle.id())
                .param("recordedAt", Timestamp.from(recordedAt))
                .param("lon", position.coordinates().lon())
                .param("lat", position.coordinates().lat())
                .param("speedKmh", position.speedKmh())
                .param("headingDeg", position.headingDeg())
                .param("duringIntervention", vehicle.status().isOnIntervention())
                .update();
    }

    private boolean updateLastPosition(long vehicleId, PositionData position, Instant recordedAt) {
        int updatedRowCount = jdbcClient
                .sql("""
                        UPDATE vehicle_radio_state
                           SET last_position = ST_SetSRID(ST_MakePoint(:lon, :lat), 4326),
                               last_position_at = :recordedAt,
                               last_speed_kmh = :speedKmh,
                               last_heading_deg = :headingDeg
                         WHERE vehicle_id = :vehicleId
                           AND (last_position_at IS NULL OR last_position_at < :recordedAt)
                        """)
                .param("lon", position.coordinates().lon())
                .param("lat", position.coordinates().lat())
                .param("recordedAt", Timestamp.from(recordedAt))
                .param("speedKmh", position.speedKmh())
                .param("headingDeg", position.headingDeg())
                .param("vehicleId", vehicleId)
                .update();
        return updatedRowCount == 1;
    }
}
