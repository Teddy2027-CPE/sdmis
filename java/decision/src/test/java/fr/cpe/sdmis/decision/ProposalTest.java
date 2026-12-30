package fr.cpe.sdmis.decision;

import static org.assertj.core.api.Assertions.assertThat;

import fr.cpe.sdmis.decision.DatabaseContainerConfiguration.BackendDatabase;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(DatabaseContainerConfiguration.class)
class ProposalTest {

    private static final int NOTIFICATION_TIMEOUT_MILLISECONDS =
            Math.toIntExact(Duration.ofSeconds(10).toMillis());

    @Autowired
    private BackendDatabase backendDatabase;

    @Autowired
    private JdbcConnectionDetails connectionDetails;

    private JdbcClient jdbcClient;

    @BeforeEach
    void useTheBackendRole() {
        jdbcClient = backendDatabase.jdbcClient();
    }

    @AfterEach
    void deleteCommittedRows() {
        jdbcClient.sql("DELETE FROM vehicle_assignment").update();
        jdbcClient.sql("DELETE FROM intervention").update();
        jdbcClient.sql("DELETE FROM incident").update();
        jdbcClient
                .sql("UPDATE vehicle SET status = 'AVAILABLE', in_service = true")
                .update();
    }

    @Test
    void proposesTheNearestVehiclesAndNotifiesTheBackend() throws Exception {
        String notification = reportAndWaitForTheProposal("HOUSE_FIRE", 3);

        Long interventionId = jdbcClient
                .sql("SELECT id FROM intervention WHERE status = 'PROPOSED' AND mode = 'AUTO' AND reason = 'INITIAL'")
                .query(Long.class)
                .single();
        assertThat(notification).isEqualTo("{\"v\":1,\"interventionId\":%d}".formatted(interventionId));
        assertThat(findProposedPlates()).containsExactly("DEMO-01", "DEMO-40", "DEMO-03", "DEMO-41");
        assertThat(findIncidentStatus()).isEqualTo("AWAITING_VALIDATION");
        assertThat(findMissingResources()).isNull();
    }

    @Test
    void neverProposesAnUnavailableVehicleAndReportsWhatIsMissing() throws Exception {
        jdbcClient
                .sql("UPDATE vehicle SET status = 'EN_ROUTE' WHERE license_plate = 'DEMO-01'")
                .update();
        jdbcClient.sql("""
                        UPDATE vehicle SET in_service = false
                         WHERE vehicle_type_id = (SELECT id FROM vehicle_type WHERE code = 'EPA')
                        """).update();

        reportAndWaitForTheProposal("HOUSE_FIRE", 2);

        assertThat(findProposedPlates()).hasSize(1).doesNotContain("DEMO-01");
        assertThat(findMissingResources()).isEqualTo("{\"v\": 1, \"EPA\": 1}");
    }

    private String reportAndWaitForTheProposal(String typeCode, int severity) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        connectionDetails.getJdbcUrl(),
                        connectionDetails.getUsername(),
                        connectionDetails.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("LISTEN proposal_ready");
            jdbcClient
                    .sql("""
                            WITH reported AS (
                              INSERT INTO incident
                                (incident_type_id, severity, processed_severity, position, occurred_at, reported_by)
                              SELECT incident_type.id, :severity, :severity,
                                     ST_SetSRID(ST_MakePoint(4.8560, 45.7600), 4326), now(), user_account.id
                                FROM incident_type, user_account
                               WHERE incident_type.code = :typeCode AND user_account.username = 'demo-operator'
                              RETURNING id
                            )
                            SELECT pg_notify('incident_to_process', '{"v":1,"incidentId":' || id || '}') FROM reported
                            """)
                    .param("severity", severity)
                    .param("typeCode", typeCode)
                    .query()
                    .singleRow();
            PGNotification[] notifications =
                    connection.unwrap(PGConnection.class).getNotifications(NOTIFICATION_TIMEOUT_MILLISECONDS);
            assertThat(notifications).hasSize(1);
            return notifications[0].getParameter();
        }
    }

    private List<String> findProposedPlates() {
        return jdbcClient.sql("""
                        SELECT vehicle.license_plate
                          FROM vehicle_assignment
                          JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                         ORDER BY vehicle_assignment.proposal_rank
                        """).query(String.class).list();
    }

    private String findIncidentStatus() {
        return jdbcClient.sql("SELECT status FROM incident").query(String.class).single();
    }

    private String findMissingResources() {
        return (String) jdbcClient
                .sql("SELECT missing_resources::text AS missing_resources FROM intervention")
                .query()
                .singleRow()
                .get("missing_resources");
    }
}
