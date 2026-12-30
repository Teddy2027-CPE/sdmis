package fr.cpe.sdmis.backend.firefighter.persistence;

import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.backend.firefighter.repository.FirefighterRepository;
import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import fr.cpe.sdmis.common.frame.Coordinates;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcFirefighterRepository implements FirefighterRepository {

    private static final String ACTIVE_FIREFIGHTER = """
            SELECT user_account.id, user_account.first_name, user_account.last_name,
                   firefighter.status, firefighter.status_changed_at, firefighter.version,
                   station.id AS station_id, station.name AS station_name, station.address AS station_address,
                   ST_Y(station.position::geometry) AS station_lat, ST_X(station.position::geometry) AS station_lon
              FROM firefighter
              JOIN user_account ON user_account.id = firefighter.user_account_id
              JOIN station ON station.id = firefighter.station_id
             WHERE user_account.keycloak_sub = :keycloakSubject AND user_account.active AND firefighter.active
            """;

    private final JdbcClient jdbcClient;

    JdbcFirefighterRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<Firefighter> findActiveByKeycloakSubject(String keycloakSubject) {
        return find(ACTIVE_FIREFIGHTER, keycloakSubject);
    }

    @Override
    public Optional<Firefighter> findAndLockActiveByKeycloakSubject(String keycloakSubject) {
        return find(ACTIVE_FIREFIGHTER + " FOR UPDATE OF firefighter", keycloakSubject);
    }

    @Override
    public void changeStatus(long firefighterId, FirefighterStatus status, Instant changedAt) {
        jdbcClient
                .sql("""
                        UPDATE firefighter
                           SET status = :status, status_changed_at = :changedAt, version = version + 1
                         WHERE user_account_id = :firefighterId
                        """)
                .param("status", status.name())
                .param("changedAt", Timestamp.from(changedAt))
                .param("firefighterId", firefighterId)
                .update();
    }

    private Optional<Firefighter> find(String query, String keycloakSubject) {
        return jdbcClient
                .sql(query)
                .param("keycloakSubject", keycloakSubject)
                .query((resultSet, rowNumber) -> toFirefighter(resultSet))
                .optional();
    }

    private static Firefighter toFirefighter(ResultSet resultSet) throws SQLException {
        return new Firefighter(
                resultSet.getLong("id"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                new Station(
                        resultSet.getLong("station_id"),
                        resultSet.getString("station_name"),
                        resultSet.getString("station_address"),
                        new Coordinates(resultSet.getDouble("station_lat"), resultSet.getDouble("station_lon"))),
                FirefighterStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("status_changed_at").toInstant(),
                resultSet.getInt("version"));
    }
}
