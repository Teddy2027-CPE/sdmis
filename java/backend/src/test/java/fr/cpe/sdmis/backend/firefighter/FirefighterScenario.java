package fr.cpe.sdmis.backend.firefighter;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

public final class FirefighterScenario {

    private final JdbcClient jdbcClient;

    public FirefighterScenario(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public static JwtRequestPostProcessor signedInAs(String username) {
        return tokenWithRole("firefighter", username);
    }

    public void createStation(String name, double lat, double lon) {
        jdbcClient
                .sql("""
                        INSERT INTO station (name, address, position)
                        VALUES (:name, 'Lyon', ST_SetSRID(ST_MakePoint(:lon, :lat), 4326))
                        """)
                .param("name", name)
                .param("lat", lat)
                .param("lon", lon)
                .update();
    }

    public long createFirefighter(String username, String stationName, String status, int minutesInStatus) {
        long accountId = jdbcClient
                .sql("""
                        INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
                        VALUES (:username, :username, 'Martin', :username)
                        RETURNING id
                        """)
                .param("username", username)
                .query(Long.class)
                .single();
        jdbcClient
                .sql("""
                        INSERT INTO firefighter (user_account_id, station_id, status, status_changed_at)
                        SELECT :accountId, id, :status, now() - make_interval(mins => :minutesInStatus)
                          FROM station WHERE name = :stationName
                        """)
                .param("accountId", accountId)
                .param("status", status)
                .param("minutesInStatus", minutesInStatus)
                .param("stationName", stationName)
                .update();
        return accountId;
    }

    public String statusOf(long firefighterId) {
        return jdbcClient
                .sql("SELECT status FROM firefighter WHERE user_account_id = :firefighterId")
                .param("firefighterId", firefighterId)
                .query(String.class)
                .single();
    }

    public void deleteEverything() {
        List.of(
                        "push_notification",
                        "idempotency_key",
                        "incident_event",
                        "crew_member",
                        "alert",
                        "fcm_token",
                        "firefighter")
                .forEach(table -> jdbcClient.sql("DELETE FROM " + table).update());
    }
}
