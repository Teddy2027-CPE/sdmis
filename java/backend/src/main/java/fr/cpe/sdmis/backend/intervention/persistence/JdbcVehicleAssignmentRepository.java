package fr.cpe.sdmis.backend.intervention.persistence;

import fr.cpe.sdmis.backend.intervention.model.ActiveAssignment;
import fr.cpe.sdmis.backend.intervention.model.AssignedVehicle;
import fr.cpe.sdmis.backend.intervention.model.DispatchedIntervention;
import fr.cpe.sdmis.backend.intervention.model.InterventionStatus;
import fr.cpe.sdmis.backend.intervention.model.VehicleAssignmentStatus;
import fr.cpe.sdmis.backend.intervention.repository.VehicleAssignmentRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcVehicleAssignmentRepository implements VehicleAssignmentRepository {

    private final JdbcClient jdbcClient;

    JdbcVehicleAssignmentRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<ActiveAssignment> findActiveByVehicleId(long vehicleId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle_assignment.id, vehicle_assignment.intervention_id, intervention.incident_id,
                               vehicle_assignment.radio_number, vehicle_assignment.status,
                               vehicle_type.code || ' ' || vehicle.radio_id AS vehicle_name
                          FROM vehicle_assignment
                          JOIN intervention ON intervention.id = vehicle_assignment.intervention_id
                          JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                         WHERE vehicle_assignment.vehicle_id = :vehicleId
                           AND vehicle_assignment.status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING')
                        """)
                .param("vehicleId", vehicleId)
                .query(ActiveAssignment.class)
                .optional();
    }

    @Override
    public void advance(long assignmentId, VehicleAssignmentStatus status, Instant recordedAt) {
        jdbcClient
                .sql("""
                        UPDATE vehicle_assignment
                           SET status = :status,
                               departed_at = CASE WHEN :status = 'EN_ROUTE' THEN :recordedAt ELSE departed_at END,
                               arrived_at = CASE WHEN :status = 'ON_SITE' THEN :recordedAt ELSE arrived_at END,
                               work_completed_at = CASE
                                 WHEN :status = 'RETURNING' THEN :recordedAt
                                 WHEN :status = 'COMPLETED' AND arrived_at IS NOT NULL
                                   THEN coalesce(work_completed_at, :recordedAt)
                                 ELSE work_completed_at END,
                               returned_at = CASE WHEN :status = 'COMPLETED' THEN :recordedAt ELSE returned_at END,
                               last_status_frame_at = :recordedAt
                         WHERE id = :assignmentId
                        """)
                .param("status", status.name())
                .param("recordedAt", Timestamp.from(recordedAt))
                .param("assignmentId", assignmentId)
                .update();
    }

    @Override
    public List<DispatchedIntervention> findDispatchedOfOpenIncidents() {
        return jdbcClient
                .sql("""
                        SELECT intervention.id, intervention.incident_id, intervention.status, intervention.validated_at,
                               intervention.version
                          FROM intervention
                          JOIN incident ON incident.id = intervention.incident_id
                         WHERE incident.status NOT IN ('CLOSED', 'CANCELLED')
                           AND intervention.status NOT IN ('PROPOSED', 'REJECTED')
                           AND intervention.validated_at IS NOT NULL
                         ORDER BY intervention.id
                        """)
                .query((resultSet, rowNumber) -> new DispatchedIntervention(
                        resultSet.getLong("id"),
                        resultSet.getLong("incident_id"),
                        InterventionStatus.valueOf(resultSet.getString("status")),
                        readInstant(resultSet, "validated_at"),
                        findVehicles(resultSet.getLong("id")),
                        resultSet.getInt("version")))
                .list();
    }

    private List<AssignedVehicle> findVehicles(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id, vehicle.radio_id, vehicle_type.code, vehicle_assignment.station_id,
                               vehicle_assignment.status, departed_at, arrived_at, work_completed_at, returned_at
                          FROM vehicle_assignment
                          JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                         WHERE vehicle_assignment.intervention_id = :interventionId
                           AND vehicle_assignment.status NOT IN ('PROPOSED', 'REMOVED')
                         ORDER BY vehicle.radio_id
                        """)
                .param("interventionId", interventionId)
                .query((resultSet, rowNumber) -> new AssignedVehicle(
                        resultSet.getLong("id"),
                        resultSet.getInt("radio_id"),
                        resultSet.getString("code"),
                        resultSet.getLong("station_id"),
                        VehicleAssignmentStatus.valueOf(resultSet.getString("status")),
                        readInstant(resultSet, "departed_at"),
                        readInstant(resultSet, "arrived_at"),
                        readInstant(resultSet, "work_completed_at"),
                        readInstant(resultSet, "returned_at")))
                .list();
    }

    private static Instant readInstant(ResultSet resultSet, String columnName) throws SQLException {
        Timestamp timestamp = resultSet.getTimestamp(columnName);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
