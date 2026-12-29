package fr.cpe.sdmis.backend.vehicle.persistence;

import fr.cpe.sdmis.backend.vehicle.model.Vehicle;
import fr.cpe.sdmis.backend.vehicle.model.VehiclePosition;
import fr.cpe.sdmis.backend.vehicle.repository.VehicleRepository;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcVehicleRepository implements VehicleRepository {

    private final JdbcClient jdbcClient;

    JdbcVehicleRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Vehicle> findAllInService() {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id, vehicle.radio_id, vehicle_type.code AS type_code, vehicle.station_id,
                               vehicle.status, vehicle.version,
                               ST_Y(last_position::geometry) AS lat, ST_X(last_position::geometry) AS lon,
                               last_speed_kmh, last_heading_deg, last_position_at
                          FROM vehicle
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                          LEFT JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                         WHERE vehicle.active AND vehicle.in_service
                         ORDER BY vehicle.radio_id
                        """)
                .query((resultSet, rowNumber) -> new Vehicle(
                        resultSet.getLong("id"),
                        resultSet.getInt("radio_id"),
                        resultSet.getString("type_code"),
                        resultSet.getLong("station_id"),
                        VehicleStatus.valueOf(resultSet.getString("status")),
                        resultSet.getInt("version"),
                        readLastPosition(resultSet)))
                .list();
    }

    private static Optional<VehiclePosition> readLastPosition(ResultSet resultSet) throws SQLException {
        Timestamp recordedAt = resultSet.getTimestamp("last_position_at");
        if (recordedAt == null) {
            return Optional.empty();
        }
        return Optional.of(new VehiclePosition(
                new Coordinates(resultSet.getDouble("lat"), resultSet.getDouble("lon")),
                resultSet.getInt("last_speed_kmh"),
                resultSet.getInt("last_heading_deg"),
                recordedAt.toInstant()));
    }
}
