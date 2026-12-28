package fr.cpe.sdmis.backend.incident;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import jakarta.persistence.EntityManager;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class IncidentApiTest {

    private static final String INCIDENTS_PATH = "/api/v1/incidents";
    private static final String TOKEN_SUBJECT = "user";
    private static final String HOUSE_FIRE = """
            {
              "typeCode": "HOUSE_FIRE",
              "severity": 2,
              "position": {"lat": 45.7578, "lon": 4.8320},
              "address": "Place Bellecour, 69002 Lyon",
              "description": "Fumée au troisième étage"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private EntityManager entityManager;

    private long operatorId;

    @BeforeEach
    void createOperator() {
        operatorId = jdbcClient
                .sql("""
                        INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
                        VALUES (:keycloakSubject, 'operator-test', 'Test', 'Operator')
                        RETURNING id
                        """)
                .param("keycloakSubject", TOKEN_SUBJECT)
                .query(Long.class)
                .single();
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "simulated_operator"})
    void reportsAnIncident(String keycloakRole) throws Exception {
        ResultActions response = report(HOUSE_FIRE, keycloakRole)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type.code").value("HOUSE_FIRE"))
                .andExpect(jsonPath("$.type.label").value("Incendie d'habitation"))
                .andExpect(jsonPath("$.severity").value(2))
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andExpect(jsonPath("$.position.lat").value(45.7578))
                .andExpect(jsonPath("$.position.lon").value(4.8320))
                .andExpect(jsonPath("$.address").value("Place Bellecour, 69002 Lyon"))
                .andExpect(jsonPath("$.description").value("Fumée au troisième étage"))
                .andExpect(jsonPath("$.reportedAt").isNotEmpty())
                .andExpect(jsonPath("$.version").value(0));

        response.andExpect(header().string(HttpHeaders.LOCATION, INCIDENTS_PATH + "/" + savedIncidentId()));
    }

    @Test
    void savesTheIncidentWithItsReporter() throws Exception {
        report(HOUSE_FIRE, "operator");

        assertThat(jdbcClient.sql("""
                                SELECT ST_Y(position::geometry) AS lat, ST_X(position::geometry) AS lon,
                                       processed_severity, reported_by, occurred_at = reported_at AS occurred_when_reported
                                  FROM incident
                                """).query().singleRow())
                .isEqualTo(Map.of(
                        "lat",
                        45.7578,
                        "lon",
                        4.8320,
                        "processed_severity",
                        2,
                        "reported_by",
                        operatorId,
                        "occurred_when_reported",
                        true));
    }

    @Test
    void writesTheReportInTheJournal() throws Exception {
        report(HOUSE_FIRE, "operator");

        assertThat(jdbcClient.sql("""
                                SELECT incident_id, type, author_id,
                                       details ->> 'v' AS details_version,
                                       details ->> 'severity' AS severity,
                                       details -> 'incidentType' ->> 'en' AS incident_type
                                  FROM incident_event
                                """).query().singleRow())
                .isEqualTo(Map.of(
                        "incident_id", savedIncidentId(),
                        "type", "INCIDENT_REPORTED",
                        "author_id", operatorId,
                        "details_version", "1",
                        "severity", "2",
                        "incident_type", "House fire"));
    }

    @Test
    void acceptsAnIncidentPlacedOnTheMap() throws Exception {
        report("""
                {"typeCode": "WILDFIRE", "severity": 1, "position": {"lat": 45.78, "lon": 4.87}}
                """, "operator")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").isEmpty())
                .andExpect(jsonPath("$.description").isEmpty());
    }

    @Test
    void readsAReportedIncident() throws Exception {
        report(HOUSE_FIRE, "operator");

        mockMvc.perform(get(INCIDENTS_PATH + "/" + savedIncidentId())
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .with(tokenWithRole("administrator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedIncidentId()))
                .andExpect(jsonPath("$.type.label").value("House fire"));
    }

    @Test
    void listsTheOpenIncidentsFromTheMostRecent() throws Exception {
        report(HOUSE_FIRE, "operator");
        report(HOUSE_FIRE.replace("HOUSE_FIRE", "ROAD_ACCIDENT"), "operator");
        report(HOUSE_FIRE.replace("HOUSE_FIRE", "WILDFIRE"), "operator");
        jdbcClient.sql("""
                UPDATE incident SET status = 'CANCELLED', cancellation_reason = 'Fausse alerte'
                 WHERE incident_type_id = (SELECT id FROM incident_type WHERE code = 'WILDFIRE')
                """).update();
        jdbcClient.sql("""
                UPDATE incident SET status = 'IN_PROGRESS', reported_at = reported_at - interval '1 hour'
                 WHERE incident_type_id = (SELECT id FROM incident_type WHERE code = 'HOUSE_FIRE')
                """).update();
        entityManager.clear();

        mockMvc.perform(get(INCIDENTS_PATH).param("status", "OPEN").with(tokenWithRole("operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type.code").value("ROAD_ACCIDENT"))
                .andExpect(jsonPath("$[1].type.code").value("HOUSE_FIRE"))
                .andExpect(jsonPath("$[1].status").value("IN_PROGRESS"));
    }

    @Test
    void refusesAListWithoutAKnownFilter() throws Exception {
        mockMvc.perform(get(INCIDENTS_PATH).with(tokenWithRole("operator"))).andExpect(status().isBadRequest());
        mockMvc.perform(get(INCIDENTS_PATH).param("status", "UNKNOWN").with(tokenWithRole("operator")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void answersNotFoundForAnUnknownIncident() throws Exception {
        mockMvc.perform(get(INCIDENTS_PATH + "/999999").with(tokenWithRole("operator")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "PLANNED_EVENT"})
    void refusesATypeThatCannotBeReported(String typeCode) throws Exception {
        report(HOUSE_FIRE.replace("HOUSE_FIRE", typeCode), "operator")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("UNKNOWN_INCIDENT_TYPE"))
                .andExpect(jsonPath("$.detail").value("Le type d'incident " + typeCode + " ne peut pas être déclaré."));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"severity\": 2, \"position\": {\"lat\": 45.7, \"lon\": 4.8}}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"position\": {\"lat\": 45.7, \"lon\": 4.8}}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"severity\": 0, \"position\": {\"lat\": 45.7, \"lon\": 4.8}}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"severity\": 4, \"position\": {\"lat\": 45.7, \"lon\": 4.8}}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"severity\": 2}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"severity\": 2, \"position\": {\"lat\": 45.7}}",
                "{\"typeCode\": \"HOUSE_FIRE\", \"severity\": 2, \"position\": {\"lat\": 91, \"lon\": 4.8}}"
            })
    void refusesAnIncompleteReport(String requestBody) throws Exception {
        report(requestBody, "operator")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void refusesAnAddressLongerThanTheDatabaseAllows() throws Exception {
        report(HOUSE_FIRE.replace("Place Bellecour", "a".repeat(256)), "operator")
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"HOUSE_FIRE", "Place Bellecour", "Fumée"})
    void refusesACharacterTheDatabaseCannotStore(String replacedText) throws Exception {
        report(HOUSE_FIRE.replace(replacedText, "\\u0000"), "operator")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void refusesAnUnknownAccount() throws Exception {
        jdbcClient.sql("UPDATE user_account SET keycloak_sub = 'someone-else'").update();

        report(HOUSE_FIRE, "operator")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_PROVISIONED"));
    }

    @Test
    void refusesADisabledAccount() throws Exception {
        jdbcClient.sql("UPDATE user_account SET active = false").update();

        report(HOUSE_FIRE, "operator")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_PROVISIONED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"administrator", "firefighter", "gateway", "simulation"})
    void refusesAReportFromOtherRoles(String keycloakRole) throws Exception {
        report(HOUSE_FIRE, keycloakRole)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"firefighter", "gateway", "simulation", "simulated_operator"})
    void refusesToShowAnIncidentToOtherRoles(String keycloakRole) throws Exception {
        mockMvc.perform(get(INCIDENTS_PATH + "/1").with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(INCIDENTS_PATH).param("status", "OPEN").with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden());
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(post(INCIDENTS_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(HOUSE_FIRE))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(INCIDENTS_PATH + "/1")).andExpect(status().isUnauthorized());
    }

    private ResultActions report(String requestBody, String keycloakRole) throws Exception {
        return mockMvc.perform(post(INCIDENTS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .with(tokenWithRole(keycloakRole)));
    }

    private long savedIncidentId() {
        return jdbcClient.sql("SELECT id FROM incident").query(Long.class).single();
    }
}
