package fr.cpe.sdmis.backend.firefighter;

import static fr.cpe.sdmis.backend.firefighter.FirefighterScenario.signedInAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.backend.intervention.DispatchScenario;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class MyProfileApiTest {

    private static final String PHONE = "{\"token\": \"phone-of-camille\", \"platform\": \"ANDROID\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    private FirefighterScenario scenario;
    private long camilleId;

    @BeforeEach
    void createFirefighters() {
        scenario = new FirefighterScenario(jdbcClient);
        scenario.createStation("Gerland", 45.73, 4.833);
        camilleId = scenario.createFirefighter("camille", "Gerland", "UNAVAILABLE", 10);
        scenario.createFirefighter("sacha", "Gerland", "AVAILABLE", 10);
    }

    @AfterEach
    void deleteCommittedRows() {
        scenario.deleteEverything();
        new DispatchScenario(jdbcClient).deleteEverything();
    }

    @Test
    void readsMyProfile() throws Exception {
        mockMvc.perform(get("/api/v1/me").with(signedInAs("camille")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(camilleId))
                .andExpect(jsonPath("$.lastName").value("Martin"))
                .andExpect(jsonPath("$.station.name").value("Gerland"))
                .andExpect(jsonPath("$.station.position.lat").value(45.73))
                .andExpect(jsonPath("$.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.statusEditable").value(true))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void refusesAnAccountThatIsNotAnActiveFirefighter() throws Exception {
        jdbcClient.sql("UPDATE firefighter SET active = false").update();

        mockMvc.perform(get("/api/v1/me").with(signedInAs("camille")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_PROVISIONED"));
    }

    @Test
    void becomesAvailableAndIgnoresARepeatedRequest() throws Exception {
        changeAvailability(true, 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.version").value(1));

        changeAvailability(true, 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));
        changeAvailability(false, 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALERTED", "MOBILIZED"})
    void cannotChangeAvailabilityWhileEngaged(String engagedStatus) throws Exception {
        jdbcClient
                .sql("UPDATE firefighter SET status = :status")
                .param("status", engagedStatus)
                .update();

        changeAvailability(false, 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STATUS_LOCKED"));
        assertThat(scenario.statusOf(camilleId)).isEqualTo(engagedStatus);
    }

    @Test
    void aPhoneFollowsTheLastSignedInAccount() throws Exception {
        String firstAnswer = registerPhone("camille", UUID.randomUUID(), PHONE)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        int phoneId = JsonPath.read(firstAnswer, "$.id");

        registerPhone("sacha", UUID.randomUUID(), PHONE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(phoneId));

        mockMvc.perform(delete("/api/v1/me/fcm-tokens/" + phoneId).with(signedInAs("camille")))
                .andExpect(status().isNoContent());
        assertThat(countPhones()).isOne();
        mockMvc.perform(delete("/api/v1/me/fcm-tokens/" + phoneId).with(signedInAs("sacha")))
                .andExpect(status().isNoContent());
        assertThat(countPhones()).isZero();
    }

    @Test
    void replaysTheFirstAnswerForTheSameKey() throws Exception {
        UUID key = UUID.randomUUID();
        String firstAnswer =
                registerPhone("camille", key, PHONE).andReturn().getResponse().getContentAsString();
        jdbcClient.sql("DELETE FROM fcm_token").update();

        registerPhone("camille", key, PHONE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(JsonPath.<Integer>read(firstAnswer, "$.id")));

        assertThat(countPhones()).isZero();
    }

    @Test
    void refusesAKeyUsedForAnotherRequest() throws Exception {
        UUID key = UUID.randomUUID();
        registerPhone("camille", key, PHONE);

        registerPhone("camille", key, PHONE.replace("ANDROID", "IOS"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
        registerPhone("sacha", key, PHONE).andExpect(status().isOk());
    }

    @Test
    void aRefusedRequestDoesNotUseItsKey() throws Exception {
        UUID key = UUID.randomUUID();
        registerPhone("camille", key, "{}").andExpect(status().isBadRequest());

        registerPhone("camille", key, PHONE).andExpect(status().isOk());
    }

    @Test
    void requiresAValidKey() throws Exception {
        mockMvc.perform(post("/api/v1/me/fcm-tokens")
                        .with(signedInAs("camille"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PHONE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(countPhones()).isZero();
    }

    @Test
    void twoIdenticalRequestsAtTheSameTimeGetTheSameAnswer() throws Exception {
        UUID key = UUID.randomUUID();
        Callable<String> request = () -> registerPhone("camille", key, PHONE)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        try (var phones = Executors.newFixedThreadPool(2)) {
            List<Integer> phoneIds = phones.invokeAll(List.of(request, request)).stream()
                    .map(answer -> JsonPath.<Integer>read(answer.resultNow(), "$.id"))
                    .distinct()
                    .toList();

            assertThat(phoneIds).hasSize(1);
        }
        assertThat(jdbcClient
                        .sql("SELECT count(*) FROM idempotency_key")
                        .query(Integer.class)
                        .single())
                .isOne();
    }

    private ResultActions changeAvailability(boolean available, int version) throws Exception {
        return mockMvc.perform(put("/api/v1/me/availability")
                .with(signedInAs("camille"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"available\": %s, \"version\": %d}".formatted(available, version)));
    }

    private ResultActions registerPhone(String username, UUID key, String body) throws Exception {
        return mockMvc.perform(post("/api/v1/me/fcm-tokens")
                .with(signedInAs(username))
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private int countPhones() {
        return jdbcClient
                .sql("SELECT count(*) FROM fcm_token")
                .query(Integer.class)
                .single();
    }
}
