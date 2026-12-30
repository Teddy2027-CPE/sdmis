package fr.cpe.sdmis.backend.radio.persistence;

import fr.cpe.sdmis.backend.radio.model.FrameReady;
import fr.cpe.sdmis.backend.radio.model.OrderRecipient;
import fr.cpe.sdmis.backend.radio.model.UnansweredOrder;
import fr.cpe.sdmis.backend.radio.model.VehicleOrder;
import fr.cpe.sdmis.backend.radio.model.VehicleOrderType;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcSentFrameRepository implements SentFrameRepository {

    private static final int SEQUENCE_COUNT = 65_536;
    private static final String ORDERS = """
            SELECT sent_frame.id, sent_frame.vehicle_id, sent_frame.intervention_id, intervention.incident_id,
                   sent_frame.frame_type
              FROM sent_frame
              JOIN intervention ON intervention.id = sent_frame.intervention_id
            """;

    private final JdbcClient jdbcClient;

    JdbcSentFrameRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public int takeNextSequence(long vehicleId) {
        return jdbcClient
                .sql("""
                        UPDATE vehicle_radio_state SET next_downlink_sequence = next_downlink_sequence + 1
                         WHERE vehicle_id = :vehicleId
                        RETURNING (next_downlink_sequence - 1) % :sequenceCount
                        """)
                .param("vehicleId", vehicleId)
                .param("sequenceCount", SEQUENCE_COUNT)
                .query(Integer.class)
                .single();
    }

    @Override
    public List<OrderRecipient> findRecipients(long interventionId, Set<Long> vehicleIds) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id AS vehicle_id, vehicle.radio_id, intervention.id AS intervention_id,
                               intervention.radio_number AS intervention_radio_number,
                               incident_type.radio_code AS incident_type_code, incident.severity,
                               ST_Y(incident.position::geometry) AS lat, ST_X(incident.position::geometry) AS lon
                          FROM intervention
                          JOIN incident ON incident.id = intervention.incident_id
                          JOIN incident_type ON incident_type.id = incident.incident_type_id
                          JOIN vehicle ON vehicle.id IN (:vehicleIds)
                         WHERE intervention.id = :interventionId
                         ORDER BY vehicle.id
                        """)
                .param("interventionId", interventionId)
                .param("vehicleIds", vehicleIds)
                .query(OrderRecipient.class)
                .list();
    }

    @Override
    public long save(OrderRecipient recipient, Frame frame, byte[] content, Instant deadline) {
        return jdbcClient
                .sql("""
                        INSERT INTO sent_frame
                          (vehicle_id, frame_type, sequence_number, intervention_id, frame, deadline_at)
                        VALUES (:vehicleId, :frameType, :sequenceNumber, :interventionId, :content, :deadline)
                        RETURNING id
                        """)
                .param("vehicleId", recipient.vehicleId())
                .param("frameType", frame.data().type().code())
                .param("sequenceNumber", frame.sequence())
                .param("interventionId", recipient.interventionId())
                .param("content", content)
                .param("deadline", Timestamp.from(deadline))
                .query(Long.class)
                .single();
    }

    @Override
    public List<FrameReady> findAllUnanswered() {
        return jdbcClient
                .sql("SELECT id, frame FROM sent_frame WHERE status IN ('PENDING', 'SENT') ORDER BY id")
                .query((resultSet, rowNumber) -> new FrameReady(resultSet.getLong("id"), resultSet.getBytes("frame")))
                .list();
    }

    @Override
    public void markSent(long frameId, Instant sentAt) {
        jdbcClient
                .sql("""
                        UPDATE sent_frame
                           SET status = CASE status WHEN 'PENDING' THEN 'SENT' ELSE status END,
                               sent_at = coalesce(sent_at, :sentAt)
                         WHERE id = :frameId
                        """)
                .param("sentAt", Timestamp.from(sentAt))
                .param("frameId", frameId)
                .update();
    }

    @Override
    public void recordEmissionCount(long frameId, int emissionCount) {
        jdbcClient
                .sql("UPDATE sent_frame SET emission_count = :emissionCount WHERE id = :frameId")
                .param("emissionCount", emissionCount)
                .param("frameId", frameId)
                .update();
    }

    @Override
    public Optional<VehicleOrder> findBySequence(long vehicleId, int sequence) {
        return jdbcClient
                .sql(ORDERS + """
                         WHERE sent_frame.vehicle_id = :vehicleId AND sent_frame.sequence_number = :sequence
                         ORDER BY sent_frame.id DESC LIMIT 1
                        """)
                .param("vehicleId", vehicleId)
                .param("sequence", sequence)
                .query(JdbcSentFrameRepository::toOrder)
                .optional();
    }

    @Override
    public boolean acknowledge(VehicleOrder order, Instant acknowledgedAt) {
        int updatedRowCount = jdbcClient
                .sql("""
                        UPDATE sent_frame SET status = 'ACKNOWLEDGED', acknowledged_at = :acknowledgedAt
                         WHERE id = :frameId AND status <> 'ACKNOWLEDGED'
                        """)
                .param("acknowledgedAt", Timestamp.from(acknowledgedAt))
                .param("frameId", order.id())
                .update();
        if (updatedRowCount == 1 && order.type() == VehicleOrderType.MISSION_ORDER) {
            jdbcClient
                    .sql("""
                            UPDATE vehicle_assignment SET mission_order_acknowledged_at = :acknowledgedAt
                             WHERE intervention_id = :interventionId AND vehicle_id = :vehicleId
                            """)
                    .param("acknowledgedAt", Timestamp.from(acknowledgedAt))
                    .param("interventionId", order.interventionId())
                    .param("vehicleId", order.vehicleId())
                    .update();
        }
        return updatedRowCount == 1;
    }

    @Override
    public List<VehicleOrder> findAndLockOverdue(Instant now) {
        jdbcClient.sql("""
                        SELECT vehicle_id FROM vehicle_radio_state
                         WHERE vehicle_id IN (SELECT vehicle_id FROM sent_frame
                                               WHERE status IN ('PENDING', 'SENT') AND deadline_at <= :now)
                         ORDER BY vehicle_id FOR UPDATE
                        """).param("now", Timestamp.from(now)).query(Long.class).list();
        return jdbcClient
                .sql(ORDERS + """
                         WHERE sent_frame.status IN ('PENDING', 'SENT') AND sent_frame.deadline_at <= :now
                         ORDER BY sent_frame.id
                        """)
                .param("now", Timestamp.from(now))
                .query(JdbcSentFrameRepository::toOrder)
                .list();
    }

    @Override
    public Optional<VehicleOrder> findAndLock(long frameId) {
        jdbcClient.sql("""
                        SELECT vehicle_id FROM vehicle_radio_state
                         WHERE vehicle_id = (SELECT vehicle_id FROM sent_frame WHERE id = :frameId) FOR UPDATE
                        """).param("frameId", frameId).query(Long.class).optional();
        return jdbcClient
                .sql(ORDERS + " WHERE sent_frame.id = :frameId")
                .param("frameId", frameId)
                .query(JdbcSentFrameRepository::toOrder)
                .optional();
    }

    @Override
    public boolean failIfUnanswered(long frameId) {
        return jdbcClient.sql("""
                        UPDATE sent_frame SET status = 'FAILED' WHERE id = :frameId AND status IN ('PENDING', 'SENT')
                        """).param("frameId", frameId).update() == 1;
    }

    @Override
    public List<Long> withdrawMissionOrders(long interventionId) {
        return jdbcClient
                .sql("""
                        UPDATE sent_frame SET status = 'FAILED'
                         WHERE intervention_id = :interventionId AND frame_type = :frameType
                           AND status IN ('PENDING', 'SENT')
                        RETURNING id
                        """)
                .param("interventionId", interventionId)
                .param("frameType", FrameType.MISSION_ORDER.code())
                .query(Long.class)
                .list();
    }

    @Override
    public List<UnansweredOrder> findLastOrdersFailed() {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id, vehicle.radio_id, vehicle_type.code, intervention.incident_id,
                               last_order.frame_type
                          FROM (SELECT DISTINCT ON (vehicle_id) vehicle_id, intervention_id, frame_type, status
                                  FROM sent_frame ORDER BY vehicle_id, id DESC) last_order
                          JOIN intervention ON intervention.id = last_order.intervention_id
                          JOIN incident ON incident.id = intervention.incident_id
                          JOIN vehicle ON vehicle.id = last_order.vehicle_id
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                          JOIN vehicle_assignment ON vehicle_assignment.intervention_id = last_order.intervention_id
                                                 AND vehicle_assignment.vehicle_id = last_order.vehicle_id
                         WHERE last_order.status = 'FAILED' AND incident.status NOT IN ('CLOSED', 'CANCELLED')
                           AND CASE last_order.frame_type
                                 WHEN :missionOrder THEN vehicle_assignment.status = 'DISPATCHED'
                                 ELSE vehicle_assignment.status <> 'COMPLETED' END
                         ORDER BY vehicle.radio_id
                        """)
                .param("missionOrder", FrameType.MISSION_ORDER.code())
                .query((resultSet, rowNumber) -> new UnansweredOrder(
                        resultSet.getLong("id"),
                        resultSet.getInt("radio_id"),
                        resultSet.getString("code"),
                        resultSet.getLong("incident_id"),
                        VehicleOrderType.fromFrameCode(resultSet.getInt("frame_type"))))
                .list();
    }

    private static VehicleOrder toOrder(ResultSet resultSet, int rowNumber) throws SQLException {
        return new VehicleOrder(
                resultSet.getLong("id"),
                resultSet.getLong("vehicle_id"),
                resultSet.getLong("intervention_id"),
                resultSet.getLong("incident_id"),
                VehicleOrderType.fromFrameCode(resultSet.getInt("frame_type")));
    }
}
