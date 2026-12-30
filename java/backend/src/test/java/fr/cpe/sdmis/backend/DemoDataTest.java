package fr.cpe.sdmis.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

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
                .hasSize(70)
                .startsWith(1)
                .endsWith(70);
    }

    @Test
    void everyStationHasTwoOrThreeVehicles() {
        assertThat(jdbcClient.sql("""
                                SELECT count(vehicle.id)
                                  FROM station LEFT JOIN vehicle ON vehicle.station_id = station.id
                                 GROUP BY station.id
                                """).query(Integer.class).list())
                .hasSize(30)
                .allMatch(vehicleCount -> vehicleCount == 2 || vehicleCount == 3);
    }

    @Test
    @Transactional
    void anExistingDatabaseKeepsItsStationsAndVehicles() {
        long vehicleId = findId("vehicle", "license_plate", "DEMO-14");
        jdbcClient
                .sql("UPDATE station SET name = 'Villeurbanne Cusset' WHERE name = 'Villeurbanne-Cusset'")
                .update();
        long formerStationId = findId("station", "name", "Villeurbanne Cusset");
        jdbcClient
                .sql("UPDATE vehicle SET station_id = :stationId, status = 'ON_SITE' WHERE id = :vehicleId")
                .param("stationId", formerStationId)
                .param("vehicleId", vehicleId)
                .update();
        jdbcClient
                .sql("DELETE FROM vehicle_radio_state WHERE vehicle_id IN (SELECT id FROM vehicle WHERE radio_id > 14)")
                .update();
        jdbcClient.sql("DELETE FROM vehicle WHERE radio_id > 14").update();

        jdbcClient.sql(readDemoVehicles()).update();

        assertThat(findId("station", "name", "Villeurbanne-Cusset")).isEqualTo(formerStationId);
        assertThat(findId("vehicle", "license_plate", "DEMO-14")).isEqualTo(vehicleId);
        assertThat(jdbcClient
                        .sql("""
                                SELECT station.name || ' ' || vehicle.status
                                  FROM vehicle JOIN station ON station.id = vehicle.station_id
                                 WHERE vehicle.id = :vehicleId
                                """)
                        .param("vehicleId", vehicleId)
                        .query(String.class)
                        .single())
                .isEqualTo("Villeurbanne-La-Doua ON_SITE");
        everyStationHasTwoOrThreeVehicles();
    }

    private static String readDemoVehicles() {
        try {
            return new ClassPathResource("db/demo/R__demo_vehicles.sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private long findId(String table, String column, String value) {
        return jdbcClient
                .sql("SELECT id FROM %s WHERE %s = :value".formatted(table, column))
                .param("value", value)
                .query(Long.class)
                .single();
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
