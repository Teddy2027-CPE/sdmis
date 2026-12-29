package fr.cpe.sdmis.backend.incident;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
class IncidentTypeApiTest {

    private static final String INCIDENT_TYPES_PATH = "/api/v1/incident-types";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator"})
    void listsTheTypesAnOperatorCanReport(String keycloakRole) throws Exception {
        mockMvc.perform(get(INCIDENT_TYPES_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"code": "HOUSE_FIRE", "label": "Incendie d'habitation", "icon": "house-fire"},
                          {"code": "MEDICAL_ASSISTANCE", "label": "Secours à personne", "icon": "medical-assistance"},
                          {"code": "ROAD_ACCIDENT", "label": "Accident de la route", "icon": "road-accident"},
                          {"code": "WILDFIRE", "label": "Feu de végétation", "icon": "wildfire"},
                          {"code": "MISCELLANEOUS_OPERATION", "label": "Inondation / opération diverse",
                           "icon": "miscellaneous-operation"}
                        ]
                        """, JsonCompareMode.LENIENT));
    }

    @Test
    void describesTheVehiclesRequiredBySeverity() throws Exception {
        mockMvc.perform(get(INCIDENT_TYPES_PATH).with(tokenWithRole("operator")))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(content().json("""
                        [
                          {"code": "HOUSE_FIRE", "requiredVehicles": [
                            {"severity": 1, "vehicleTypeCode": "FPT", "quantity": 1},
                            {"severity": 2, "vehicleTypeCode": "FPT", "quantity": 1},
                            {"severity": 2, "vehicleTypeCode": "EPA", "quantity": 1},
                            {"severity": 3, "vehicleTypeCode": "FPT", "quantity": 2},
                            {"severity": 3, "vehicleTypeCode": "EPA", "quantity": 1},
                            {"severity": 3, "vehicleTypeCode": "VSAV", "quantity": 1}
                          ]},
                          {}, {}, {}, {}
                        ]
                        """, JsonCompareMode.LENIENT));
    }

    @Test
    void translatesLabelsToTheRequestedLanguage() throws Exception {
        mockMvc.perform(get(INCIDENT_TYPES_PATH)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .with(tokenWithRole("operator")))
                .andExpect(jsonPath("$[0].label").value("House fire"));
    }

    @Test
    @Transactional
    void hidesInactiveTypes() throws Exception {
        jdbcClient
                .sql("UPDATE incident_type SET active = false WHERE code = 'WILDFIRE'")
                .update();

        mockMvc.perform(get(INCIDENT_TYPES_PATH).with(tokenWithRole("operator")))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.code == 'WILDFIRE')]").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"firefighter", "gateway", "simulation", "simulated_operator"})
    void refusesOtherRoles(String keycloakRole) throws Exception {
        mockMvc.perform(get(INCIDENT_TYPES_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(get(INCIDENT_TYPES_PATH)).andExpect(status().isUnauthorized());
    }
}
