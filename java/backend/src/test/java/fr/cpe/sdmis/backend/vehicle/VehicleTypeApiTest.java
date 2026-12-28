package fr.cpe.sdmis.backend.vehicle;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
class VehicleTypeApiTest {

    private static final String VEHICLE_TYPES_PATH = "/api/v1/vehicle-types";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator", "firefighter"})
    void listsTheVehicleTypesOfTheContract(String keycloakRole) throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"code": "FPT", "label": "Fourgon pompe-tonne"},
                          {"code": "EPA", "label": "Échelle pivotante automatique"},
                          {"code": "VSAV", "label": "Véhicule de secours et d'assistance aux victimes"},
                          {"code": "VSR", "label": "Véhicule de secours routier"},
                          {"code": "CCF", "label": "Camion-citerne feux de forêt"},
                          {"code": "VTU", "label": "Véhicule tous usages"}
                        ]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void translatesLabelsToTheRequestedLanguage() throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en-GB,en;q=0.9")
                        .with(tokenWithRole("firefighter")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].code").value("EPA"))
                .andExpect(jsonPath("$[1].label").value("Turntable ladder"));
    }

    @Test
    void answersInFrenchWhenTheLanguageIsNotSupported() throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "de")
                        .with(tokenWithRole("firefighter")))
                .andExpect(jsonPath("$[1].label").value("Échelle pivotante automatique"));
    }

    @Test
    void translatesErrorsRaisedBeforeTheController() throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH).header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Not authenticated"))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    @Transactional
    void hidesInactiveVehicleTypes() throws Exception {
        jdbcClient
                .sql("UPDATE vehicle_type SET active = false WHERE code = 'VTU'")
                .update();

        mockMvc.perform(get(VEHICLE_TYPES_PATH).with(tokenWithRole("firefighter")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[?(@.code == 'VTU')]").isEmpty());
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Non authentifié"))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"gateway", "simulation", "simulated_operator", "unknown"})
    void refusesOtherRoles(String keycloakRole) throws Exception {
        mockMvc.perform(get(VEHICLE_TYPES_PATH).with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @Test
    void describesFrameworkErrorsAsProblems() throws Exception {
        mockMvc.perform(get("/api/v1/unknown").with(tokenWithRole("firefighter")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
        mockMvc.perform(post(VEHICLE_TYPES_PATH).with(tokenWithRole("firefighter")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
