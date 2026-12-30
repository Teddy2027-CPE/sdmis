package fr.cpe.sdmis.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

@IntegrationTest
@ActiveProfiles("demo")
class DemoDataTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void demoVehiclesAreReadyToReceiveFrames() {
        assertThat(jdbcClient.sql("""
                                SELECT vehicle.radio_id
                                  FROM vehicle
                                  JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                                 WHERE vehicle.simulated
                                 ORDER BY vehicle.radio_id
                                """).query(Integer.class).list())
                .hasSize(14)
                .startsWith(1)
                .endsWith(14);
    }

    @Test
    void demoOperatorMatchesTheLocalKeycloakAccount() throws IOException {
        assertAccountMatchesKeycloak("demo-operator", "../../infra/keycloak/local/sdmis-users-0.json");
    }

    @Test
    void demoFirefightersMatchTheLocalKeycloakAccounts() throws IOException {
        List<String> usernames = jdbcClient.sql("""
                        SELECT user_account.username
                          FROM firefighter JOIN user_account ON user_account.id = firefighter.user_account_id
                         WHERE firefighter.status = 'AVAILABLE'
                        """).query(String.class).list();

        assertThat(usernames).hasSize(6);
        for (String username : usernames) {
            assertAccountMatchesKeycloak(username, "../../infra/keycloak/local/sdmis-users-0.json");
        }
    }

    @Test
    void testAdministratorMatchesTheKeycloakAccount() throws IOException {
        assertAccountMatchesKeycloak("pompier", "../../infra/keycloak/realm-sdmis.json");
    }

    private void assertAccountMatchesKeycloak(String username, String keycloakFile) throws IOException {
        String keycloakSubject = jdbcClient
                .sql("SELECT keycloak_sub FROM user_account WHERE username = :username AND active")
                .param("username", username)
                .query(String.class)
                .single();

        assertThat(Files.readString(Path.of(keycloakFile)))
                .containsPattern("\"id\": \"" + keycloakSubject + "\",\\s+\"username\": \"" + username + "\"");
    }

    @Test
    void demoVehiclesCoverTheMostDemandingIncident() {
        assertThat(jdbcClient.sql("""
                                SELECT vehicle_type.code
                                  FROM required_resource
                                  JOIN vehicle_type ON vehicle_type.id = required_resource.vehicle_type_id
                                 WHERE required_resource.quantity > (
                                         SELECT count(*) FROM vehicle WHERE vehicle.vehicle_type_id = vehicle_type.id)
                                """).query(String.class).list()).isEmpty();
    }
}
