package fr.cpe.sdmis.backend.mobilization.persistence;

import fr.cpe.sdmis.backend.mobilization.model.CrewMember;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import fr.cpe.sdmis.backend.mobilization.repository.CrewRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCrewRepository implements CrewRepository {

    private static final String CREWS = """
            SELECT * FROM (
              SELECT vehicle_assignment.id AS assignment_id, vehicle_assignment.intervention_id,
                     intervention.incident_id, vehicle.id AS vehicle_id,
                     vehicle.radio_id, vehicle_type.code AS type_code,
                     vehicle_assignment.alert_round, vehicle_assignment.status <> 'DISPATCHED' AS departed, vehicle_assignment.status AS assignment_status,
                     vehicle_assignment.crew_complete_at IS NOT NULL AS complete,
                     vehicle_type.min_crew AS minimum_size,
                     (SELECT count(*) FROM crew_member
                       WHERE crew_member.vehicle_assignment_id = vehicle_assignment.id
                         AND crew_member.released_at IS NULL) AS size,
                     (SELECT count(*) FROM alert
                       WHERE alert.vehicle_assignment_id = vehicle_assignment.id
                         AND alert.status = 'SENT') AS pending_alert_count
                FROM vehicle_assignment
                JOIN intervention ON intervention.id = vehicle_assignment.intervention_id
                JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id) crew
            """;
    private static final String WITH_VEHICLE_AT_WORK =
            " AND assignment_status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE')";

    private final JdbcClient jdbcClient;

    JdbcCrewRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<VehicleCrew> findActive(long interventionId, Set<Long> vehicleIds) {
        return jdbcClient
                .sql(CREWS + " WHERE intervention_id = :interventionId AND vehicle_id IN (:vehicleIds)"
                        + WITH_VEHICLE_AT_WORK + " ORDER BY assignment_id")
                .param("interventionId", interventionId)
                .param("vehicleIds", vehicleIds)
                .query(VehicleCrew.class)
                .list();
    }

    @Override
    public Optional<VehicleCrew> findActive(long assignmentId) {
        return jdbcClient
                .sql(CREWS + " WHERE assignment_id = :assignmentId" + WITH_VEHICLE_AT_WORK)
                .param("assignmentId", assignmentId)
                .query(VehicleCrew.class)
                .optional();
    }

    @Override
    public List<VehicleCrew> findAllActive() {
        return jdbcClient
                .sql(CREWS + " WHERE true" + WITH_VEHICLE_AT_WORK + " ORDER BY assignment_id")
                .query(VehicleCrew.class)
                .list();
    }

    @Override
    public List<CrewMember> findMembers(long assignmentId) {
        return jdbcClient
                .sql("""
                        SELECT crew_member.firefighter_id, user_account.first_name, user_account.last_name
                          FROM crew_member
                          JOIN user_account ON user_account.id = crew_member.firefighter_id
                         WHERE crew_member.vehicle_assignment_id = :assignmentId AND crew_member.released_at IS NULL
                         ORDER BY crew_member.mobilized_at, crew_member.id
                        """)
                .param("assignmentId", assignmentId)
                .query(CrewMember.class)
                .list();
    }

    @Override
    public void startNextAlertRound(long assignmentId) {
        jdbcClient
                .sql("UPDATE vehicle_assignment SET alert_round = alert_round + 1 WHERE id = :assignmentId")
                .param("assignmentId", assignmentId)
                .update();
    }

    @Override
    public List<VehicleCrew> findStillMobilized(long vehicleId) {
        return jdbcClient
                .sql(CREWS + " WHERE vehicle_id = :vehicleId AND (size > 0 OR pending_alert_count > 0)"
                        + " ORDER BY intervention_id")
                .param("vehicleId", vehicleId)
                .query(VehicleCrew.class)
                .list();
    }

    @Override
    public void addAlerted(long alertId, long firefighterId, Instant mobilizedAt) {
        jdbcClient
                .sql("""
                        INSERT INTO crew_member
                          (intervention_id, firefighter_id, vehicle_assignment_id, station_id, origin, alert_id,
                           was_available, mobilized_at)
                        SELECT alert.intervention_id, alert.firefighter_id, alert.vehicle_assignment_id,
                               firefighter.station_id, 'ALERT', alert.id, true, :mobilizedAt
                          FROM alert
                          JOIN firefighter ON firefighter.user_account_id = alert.firefighter_id
                         WHERE alert.id = :alertId AND alert.firefighter_id = :firefighterId
                        """)
                .param("mobilizedAt", Timestamp.from(mobilizedAt))
                .param("alertId", alertId)
                .param("firefighterId", firefighterId)
                .update();
    }

    @Override
    public void markComplete(long assignmentId, Instant completeAt) {
        jdbcClient
                .sql("UPDATE vehicle_assignment SET crew_complete_at = :completeAt WHERE id = :assignmentId")
                .param("completeAt", Timestamp.from(completeAt))
                .param("assignmentId", assignmentId)
                .update();
    }

    @Override
    public void release(long assignmentId, Instant releasedAt) {
        jdbcClient
                .sql("""
                        WITH released AS (
                          UPDATE crew_member SET released_at = :releasedAt
                           WHERE vehicle_assignment_id = :assignmentId AND released_at IS NULL
                          RETURNING firefighter_id, was_available)
                        UPDATE firefighter
                           SET status = CASE WHEN released.was_available THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END,
                               status_changed_at = :releasedAt, version = version + 1
                          FROM released
                         WHERE firefighter.user_account_id = released.firefighter_id
                        """)
                .param("releasedAt", Timestamp.from(releasedAt))
                .param("assignmentId", assignmentId)
                .update();
    }
}
