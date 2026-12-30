package fr.cpe.sdmis.backend.mobilization.persistence;

import fr.cpe.sdmis.backend.mobilization.model.Alert;
import fr.cpe.sdmis.backend.mobilization.model.AlertedIncident;
import fr.cpe.sdmis.backend.mobilization.model.AlertedVehicle;
import fr.cpe.sdmis.backend.mobilization.model.ReceivedAlert;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.AlertRepository;
import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.common.firefighter.AlertStatus;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcAlertRepository implements AlertRepository {

    private static final TypeReference<Map<String, String>> TRANSLATIONS = new TypeReference<>() {};
    private static final String RETURNED_ALERT = """
            RETURNING id, intervention_id, vehicle_assignment_id AS assignment_id, firefighter_id, status, expires_at
            """;
    private static final String RECEIVED_ALERTS = """
            SELECT alert.id, alert.status, alert.sent_at, alert.expires_at, alert.responded_at, alert.intervention_id,
                   incident.id AS incident_id, incident_type.code AS incident_type_code,
                   incident_type.label::text AS incident_type_label, incident.severity,
                   incident.status AS incident_status, incident.address AS incident_address,
                   ST_Y(incident.position::geometry) AS incident_lat, ST_X(incident.position::geometry) AS incident_lon,
                   vehicle.id AS vehicle_id, vehicle.license_plate, vehicle_type.code AS vehicle_type_code,
                   vehicle_type.label::text AS vehicle_type_label, vehicle.status AS vehicle_status,
                   station.id AS station_id, station.name AS station_name, station.address AS station_address,
                   ST_Y(station.position::geometry) AS station_lat, ST_X(station.position::geometry) AS station_lon
              FROM alert
              JOIN intervention ON intervention.id = alert.intervention_id
              JOIN incident ON incident.id = intervention.incident_id
              JOIN incident_type ON incident_type.id = incident.incident_type_id
              JOIN vehicle_assignment ON vehicle_assignment.id = alert.vehicle_assignment_id
              JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
              JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
              JOIN station ON station.id = vehicle_assignment.station_id
             WHERE alert.firefighter_id = :firefighterId
            """;

    private final JdbcClient jdbcClient;
    private final JsonMapper jsonMapper;

    JdbcAlertRepository(JdbcClient jdbcClient, JsonMapper jsonMapper) {
        this.jdbcClient = jdbcClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public List<Long> findAndLockNextFirefighters(VehicleCrew crew, int count) {
        return jdbcClient
                .sql("""
                        SELECT firefighter.user_account_id
                          FROM firefighter
                          JOIN user_account ON user_account.id = firefighter.user_account_id
                          JOIN station ON station.id = firefighter.station_id
                          JOIN vehicle_assignment ON vehicle_assignment.id = :assignmentId
                          JOIN station vehicle_station ON vehicle_station.id = vehicle_assignment.station_id
                         WHERE firefighter.active AND user_account.active AND firefighter.status = 'AVAILABLE'
                           AND NOT EXISTS (
                             SELECT 1 FROM alert
                              WHERE alert.firefighter_id = firefighter.user_account_id
                                AND ((alert.vehicle_assignment_id = :assignmentId AND alert.alert_round = :alertRound)
                                     OR (:alertRound = 0 AND alert.intervention_id = :interventionId
                                         AND alert.status IN ('DECLINED', 'EXPIRED'))))
                         ORDER BY ST_Distance(station.position, vehicle_station.position),
                                  firefighter.status_changed_at, firefighter.user_account_id
                         LIMIT :count
                           FOR UPDATE OF firefighter SKIP LOCKED
                        """)
                .param("assignmentId", crew.assignmentId())
                .param("alertRound", crew.alertRound())
                .param("interventionId", crew.interventionId())
                .param("count", count)
                .query(Long.class)
                .list();
    }

    @Override
    public long send(VehicleCrew crew, long firefighterId, Instant sentAt, Instant expiresAt) {
        return jdbcClient
                .sql("""
                        INSERT INTO alert
                          (intervention_id, vehicle_assignment_id, firefighter_id, rank, alert_round, sent_at, expires_at)
                        SELECT :interventionId, :assignmentId, :firefighterId, count(*) + 1, :alertRound,
                               :sentAt, :expiresAt
                          FROM alert WHERE vehicle_assignment_id = :assignmentId
                        RETURNING id
                        """)
                .param("interventionId", crew.interventionId())
                .param("assignmentId", crew.assignmentId())
                .param("firefighterId", firefighterId)
                .param("alertRound", crew.alertRound())
                .param("sentAt", Timestamp.from(sentAt))
                .param("expiresAt", Timestamp.from(expiresAt))
                .query(Long.class)
                .single();
    }

    @Override
    public Optional<Alert> findOwnedBy(long firefighterId, long alertId) {
        return jdbcClient
                .sql("""
                        SELECT id, intervention_id, vehicle_assignment_id AS assignment_id, firefighter_id, status,
                               expires_at
                          FROM alert WHERE id = :alertId AND firefighter_id = :firefighterId
                        """)
                .param("alertId", alertId)
                .param("firefighterId", firefighterId)
                .query(Alert.class)
                .optional();
    }

    @Override
    public void changeStatus(long alertId, AlertStatus status, Instant respondedAt) {
        jdbcClient
                .sql("UPDATE alert SET status = :status, responded_at = :respondedAt WHERE id = :alertId")
                .param("status", status.name())
                .param("respondedAt", Timestamp.from(respondedAt))
                .param("alertId", alertId)
                .update();
    }

    @Override
    public List<Long> findInterventionsWithOverdueAlerts(Instant now) {
        return jdbcClient
                .sql("""
                        SELECT DISTINCT intervention_id FROM alert
                         WHERE status = 'SENT' AND expires_at <= :now ORDER BY intervention_id
                        """)
                .param("now", Timestamp.from(now))
                .query(Long.class)
                .list();
    }

    @Override
    public List<Alert> expireOverdue(long interventionId, Instant now) {
        return jdbcClient
                .sql("""
                        UPDATE alert SET status = 'EXPIRED'
                         WHERE intervention_id = :interventionId AND status = 'SENT' AND expires_at <= :now
                        """ + RETURNED_ALERT)
                .param("interventionId", interventionId)
                .param("now", Timestamp.from(now))
                .query(Alert.class)
                .list();
    }

    @Override
    public List<Alert> cancelPending(long assignmentId) {
        return jdbcClient
                .sql("""
                        UPDATE alert SET status = 'CANCELLED'
                         WHERE vehicle_assignment_id = :assignmentId AND status = 'SENT'
                        """ + RETURNED_ALERT)
                .param("assignmentId", assignmentId)
                .query(Alert.class)
                .list();
    }

    @Override
    public List<ReceivedAlert> findLatest(long firefighterId, Optional<AlertStatus> status, int limit) {
        return jdbcClient
                .sql(RECEIVED_ALERTS + """
                        AND (:status::varchar IS NULL OR alert.status = :status::varchar)
                        ORDER BY alert.sent_at DESC, alert.id DESC LIMIT :limit
                        """)
                .param("firefighterId", firefighterId)
                .param("status", status.map(AlertStatus::name).orElse(null), Types.VARCHAR)
                .param("limit", limit)
                .query((resultSet, rowNumber) -> toReceivedAlert(resultSet))
                .list();
    }

    @Override
    public Optional<ReceivedAlert> findReceived(long firefighterId, long alertId) {
        return jdbcClient
                .sql(RECEIVED_ALERTS + " AND alert.id = :alertId")
                .param("firefighterId", firefighterId)
                .param("alertId", alertId)
                .query((resultSet, rowNumber) -> toReceivedAlert(resultSet))
                .optional();
    }

    private ReceivedAlert toReceivedAlert(ResultSet resultSet) throws SQLException {
        Timestamp respondedAt = resultSet.getTimestamp("responded_at");
        return new ReceivedAlert(
                resultSet.getLong("id"),
                AlertStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("sent_at").toInstant(),
                resultSet.getTimestamp("expires_at").toInstant(),
                respondedAt == null ? null : respondedAt.toInstant(),
                resultSet.getLong("intervention_id"),
                new AlertedIncident(
                        resultSet.getLong("incident_id"),
                        resultSet.getString("incident_type_code"),
                        readLabel(resultSet.getString("incident_type_label")),
                        resultSet.getInt("severity"),
                        IncidentStatus.valueOf(resultSet.getString("incident_status")),
                        resultSet.getString("incident_address"),
                        new Coordinates(resultSet.getDouble("incident_lat"), resultSet.getDouble("incident_lon"))),
                new AlertedVehicle(
                        resultSet.getLong("vehicle_id"),
                        resultSet.getString("license_plate"),
                        resultSet.getString("vehicle_type_code"),
                        readLabel(resultSet.getString("vehicle_type_label")),
                        VehicleStatus.valueOf(resultSet.getString("vehicle_status"))),
                new Station(
                        resultSet.getLong("station_id"),
                        resultSet.getString("station_name"),
                        resultSet.getString("station_address"),
                        new Coordinates(resultSet.getDouble("station_lat"), resultSet.getDouble("station_lon"))));
    }

    private LocalizedText readLabel(String label) {
        return new LocalizedText(jsonMapper.readValue(label, TRANSLATIONS));
    }
}
