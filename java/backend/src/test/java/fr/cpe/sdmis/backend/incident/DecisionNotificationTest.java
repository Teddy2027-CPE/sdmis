package fr.cpe.sdmis.backend.incident;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import java.sql.Connection;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class DecisionNotificationTest {

    private static final int NOTIFICATION_TIMEOUT_MILLISECONDS = 5_000;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void createOperator() {
        jdbcClient.sql("""
                INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
                VALUES ('user', 'operator-test', 'Test', 'Operator')
                """).update();
    }

    @AfterEach
    void deleteCommittedRows() {
        jdbcClient.sql("DELETE FROM incident_event").update();
        jdbcClient.sql("DELETE FROM incident").update();
        jdbcClient.sql("DELETE FROM user_account").update();
    }

    @Test
    void theDecisionServiceIsNotifiedOfAReportedIncident() throws Exception {
        try (Connection connection = dataSource.getConnection();
                Statement statement = connection.createStatement()) {
            statement.execute("LISTEN incident_to_process");

            mockMvc.perform(post("/api/v1/incidents")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"typeCode": "WILDFIRE", "severity": 1, "position": {"lat": 45.78, "lon": 4.87}}
                                    """)
                            .with(tokenWithRole("operator")))
                    .andExpect(status().isCreated());

            PGNotification[] notifications =
                    connection.unwrap(PGConnection.class).getNotifications(NOTIFICATION_TIMEOUT_MILLISECONDS);
            statement.execute("UNLISTEN *");

            long incidentId =
                    jdbcClient.sql("SELECT id FROM incident").query(Long.class).single();
            assertThat(notifications)
                    .extracting(PGNotification::getParameter)
                    .containsExactly(
                            "{\"v\":1,\"incidentId\":%d,\"reinforcementRequestId\":null}".formatted(incidentId));
        }
    }
}
