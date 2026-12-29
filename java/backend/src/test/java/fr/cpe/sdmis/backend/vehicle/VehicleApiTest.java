package fr.cpe.sdmis.backend.vehicle;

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
class VehicleApiTest {

    private static final String VEHICLES_PATH = "/api/v1/vehicles";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void createVehicles() {
        jdbcClient.sql("""
                INSERT INTO station (name, address, position)
                VALUES ('Gerland', 'Lyon 7e', ST_SetSRID(ST_MakePoint(4.833, 45.73), 4326))
                """).update();
        jdbcClient.sql("""
                INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id, status, in_service, active)
                SELECT test_vehicle.radio_id, 'TEST-' || test_vehicle.radio_id, vehicle_type.id, station.id,
                       test_vehicle.status, test_vehicle.in_service, test_vehicle.active
                  FROM (VALUES
                    (12, 'AVAILABLE', true, true),
                    (11, 'EN_ROUTE', true, true),
                    (13, 'AVAILABLE', false, true),
                    (14, 'AVAILABLE', true, false)
                  ) AS test_vehicle (radio_id, status, in_service, active)
                  JOIN vehicle_type ON vehicle_type.code = 'FPT'
                  JOIN station ON station.name = 'Gerland'
                """).update();
        jdbcClient.sql("""
                INSERT INTO vehicle_radio_state
                  (vehicle_id, last_position, last_position_at, last_speed_kmh, last_heading_deg)
                SELECT id, ST_SetSRID(ST_MakePoint(4.832, 45.7578), 4326), '2026-12-09T14:30:00Z', 50, 90
                  FROM vehicle WHERE radio_id = 11
                """).update();
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator"})
    void listsVehiclesInServiceWithTheirLastPosition(String keycloakRole) throws Exception {
        mockMvc.perform(get(VEHICLES_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].radioId").value(11))
                .andExpect(jsonPath("$[0].typeCode").value("FPT"))
                .andExpect(jsonPath("$[0].status").value("EN_ROUTE"))
                .andExpect(jsonPath("$[0].version").value(0))
                .andExpect(jsonPath("$[0].lastPosition.coordinates.lat").value(45.7578))
                .andExpect(jsonPath("$[0].lastPosition.coordinates.lon").value(4.832))
                .andExpect(jsonPath("$[0].lastPosition.speedKmh").value(50))
                .andExpect(jsonPath("$[0].lastPosition.headingDeg").value(90))
                .andExpect(jsonPath("$[0].lastPosition.recordedAt").value("2026-12-09T14:30:00Z"))
                .andExpect(jsonPath("$[1].radioId").value(12))
                .andExpect(jsonPath("$[1].lastPosition").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"firefighter", "gateway", "simulation", "simulated_operator"})
    void refusesOtherRoles(String keycloakRole) throws Exception {
        mockMvc.perform(get(VEHICLES_PATH).with(tokenWithRole(keycloakRole))).andExpect(status().isForbidden());
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(get(VEHICLES_PATH)).andExpect(status().isUnauthorized());
    }
}
