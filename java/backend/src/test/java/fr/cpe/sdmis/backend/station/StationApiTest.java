package fr.cpe.sdmis.backend.station;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class StationApiTest {

    private static final String STATIONS_PATH = "/api/v1/stations";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void createStations() {
        jdbcClient.sql("""
                INSERT INTO station (name, address, position, active) VALUES
                  ('Gerland', 'Lyon 7e', ST_SetSRID(ST_MakePoint(4.833, 45.73), 4326), true),
                  ('Cusset', 'Villeurbanne', ST_SetSRID(ST_MakePoint(4.9, 45.766), 4326), true),
                  ('Ancienne', 'Lyon 1er', ST_SetSRID(ST_MakePoint(4.83, 45.76), 4326), false)
                """).update();
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator"})
    void listsActiveStationsByName(String keycloakRole) throws Exception {
        mockMvc.perform(get(STATIONS_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Cusset"))
                .andExpect(jsonPath("$[0].address").value("Villeurbanne"))
                .andExpect(jsonPath("$[0].position.lat").value(45.766))
                .andExpect(jsonPath("$[0].position.lon").value(4.9))
                .andExpect(jsonPath("$[1].name").value("Gerland"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"firefighter", "gateway", "simulation", "simulated_operator"})
    void refusesOtherRoles(String keycloakRole) throws Exception {
        mockMvc.perform(get(STATIONS_PATH).with(tokenWithRole(keycloakRole))).andExpect(status().isForbidden());
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(get(STATIONS_PATH)).andExpect(status().isUnauthorized());
    }
}
