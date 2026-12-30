package fr.cpe.sdmis.backend.intervention;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;

public final class DispatchScenario {

    public static final String OPERATOR_SUBJECT = "user";

    private final JdbcClient jdbcClient;

    public DispatchScenario(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void createStationAndOperator() {
        jdbcClient.sql("""
                INSERT INTO station (name, address, position)
                VALUES ('Gerland', 'Lyon 7e', ST_SetSRID(ST_MakePoint(4.833, 45.73), 4326))
                """).update();
        jdbcClient.sql("""
                        INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
                        VALUES (:subject, 'operator-test', 'Test', 'Operator')
                        """).param("subject", OPERATOR_SUBJECT).update();
    }

    public long createVehicle(int radioId, String typeCode) {
        long vehicleId = jdbcClient
                .sql("""
                        INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id)
                        SELECT :radioId, 'TEST-' || :radioId, vehicle_type.id, station.id
                          FROM vehicle_type CROSS JOIN station WHERE vehicle_type.code = :typeCode
                        RETURNING id
                        """)
                .param("radioId", radioId)
                .param("typeCode", typeCode)
                .query(Long.class)
                .single();
        jdbcClient
                .sql("INSERT INTO vehicle_radio_state (vehicle_id) VALUES (:vehicleId)")
                .param("vehicleId", vehicleId)
                .update();
        return vehicleId;
    }

    public long createHouseFire(String status) {
        return jdbcClient.sql("""
                        INSERT INTO incident
                          (incident_type_id, severity, processed_severity, status, position, occurred_at, reported_by)
                        SELECT incident_type.id, 2, 2, :status, ST_SetSRID(ST_MakePoint(4.85, 45.75), 4326), now(),
                               user_account.id
                          FROM incident_type CROSS JOIN user_account
                         WHERE incident_type.code = 'HOUSE_FIRE'
                        RETURNING id
                        """).param("status", status).query(Long.class).single();
    }

    public long createProposal(long incidentId, Long... vehicleIds) {
        long interventionId = jdbcClient
                .sql("""
                        INSERT INTO intervention (incident_id, status, mode, reason, proposed_firefighter_count)
                        VALUES (:incidentId, 'PROPOSED', 'AUTO', 'INITIAL', 6)
                        RETURNING id
                        """)
                .param("incidentId", incidentId)
                .query(Long.class)
                .single();
        jdbcClient
                .sql("""
                        INSERT INTO vehicle_assignment (intervention_id, vehicle_id, station_id, status, proposal_rank)
                        SELECT :interventionId, id, station_id, 'PROPOSED', 1 FROM vehicle WHERE id IN (:vehicleIds)
                        """)
                .param("interventionId", interventionId)
                .param("vehicleIds", List.of(vehicleIds))
                .update();
        return interventionId;
    }

    public String statusOf(String table, long id) {
        return jdbcClient
                .sql("SELECT status FROM " + table + " WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .single();
    }

    public List<String> assignments(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.radio_id || ' ' || vehicle_assignment.status
                               || CASE WHEN compatibility_override THEN ' override' ELSE '' END
                          FROM vehicle_assignment JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                         WHERE intervention_id = :interventionId ORDER BY vehicle.radio_id
                        """)
                .param("interventionId", interventionId)
                .query(String.class)
                .list();
    }

    public List<String> journal(long incidentId) {
        return jdbcClient
                .sql("SELECT type FROM incident_event WHERE incident_id = :incidentId ORDER BY id")
                .param("incidentId", incidentId)
                .query(String.class)
                .list();
    }

    public void deleteEverything() {
        List.of(
                        "incident_event",
                        "sent_frame",
                        "received_frame",
                        "vehicle_assignment",
                        "intervention",
                        "incident",
                        "vehicle_radio_state",
                        "vehicle",
                        "station",
                        "user_account")
                .forEach(table -> jdbcClient.sql("DELETE FROM " + table).update());
    }
}
