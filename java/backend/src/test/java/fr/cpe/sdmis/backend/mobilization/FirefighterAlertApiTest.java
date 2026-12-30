package fr.cpe.sdmis.backend.mobilization;

import static fr.cpe.sdmis.backend.firefighter.FirefighterScenario.signedInAs;
import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.backend.firefighter.FirefighterScenario;
import fr.cpe.sdmis.backend.intervention.DispatchScenario;
import fr.cpe.sdmis.backend.mobilization.usecase.ExpireAlertsUseCase;
import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.NotificationType;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import fr.cpe.sdmis.backend.notification.repository.PhoneNotifier;
import fr.cpe.sdmis.backend.radio.usecase.ReceiveFrameUseCase;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
@TestPropertySource(properties = "sdmis.firefighter-mobilization.enabled=true")
class FirefighterAlertApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @MockitoBean
    private PhoneNotifier phoneNotifier;

    @Autowired
    private ExpireAlertsUseCase expireAlertsUseCase;

    @Autowired
    private ReceiveFrameUseCase receiveFrameUseCase;

    private int frameCount;
    private DispatchScenario dispatch;
    private FirefighterScenario firefighters;
    private long ladderId;
    private long incidentId;
    private long camilleId;
    private long sachaId;
    private long alixId;
    private long noaId;

    @BeforeEach
    void createVehicleAndFirefighters() {
        dispatch = new DispatchScenario(jdbcClient);
        firefighters = new FirefighterScenario(jdbcClient);
        dispatch.createStationAndOperator();
        ladderId = dispatch.createVehicle(12, "EPA");
        incidentId = dispatch.createHouseFire("AWAITING_VALIDATION");
        firefighters.createStation("Duchère", 45.79, 4.80);
        firefighters.createStation("Confluence", 45.74, 4.82);
        camilleId = firefighters.createFirefighter("camille", "Gerland", "AVAILABLE", 30);
        sachaId = firefighters.createFirefighter("sacha", "Gerland", "AVAILABLE", 20);
        alixId = firefighters.createFirefighter("alix", "Duchère", "AVAILABLE", 90);
        noaId = firefighters.createFirefighter("noa", "Confluence", "AVAILABLE", 10);
        firefighters.createFirefighter("lou", "Gerland", "UNAVAILABLE", 90);
    }

    @AfterEach
    void deleteCommittedRows() {
        await().atMost(Duration.ofSeconds(5)).until(this::areNotificationsRecorded);
        firefighters.deleteEverything();
        dispatch.deleteEverything();
    }

    @Test
    void alertsAsManyFirefightersAsTheVehicleNeedsStartingWithItsStation() throws Exception {
        long interventionId = dispatchLadder();

        assertThat(alerts()).containsExactly("camille SENT", "sacha SENT");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("ALERTED");
        assertThat(firefighters.statusOf(noaId)).isEqualTo("AVAILABLE");
        assertThat(dispatch.journal(incidentId)).containsExactly("INTERVENTION_VALIDATED", "ALERT_SENT", "ALERT_SENT");
        mockMvc.perform(get("/api/v1/me/alerts")
                        .param("status", "SENT")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .with(signedInAs("camille")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(alertOf(camilleId)))
                .andExpect(jsonPath("$[0].status").value("SENT"))
                .andExpect(jsonPath("$[0].respondedAt").isEmpty())
                .andExpect(jsonPath("$[0].interventionId").value(interventionId))
                .andExpect(jsonPath("$[0].incident.type.code").value("HOUSE_FIRE"))
                .andExpect(jsonPath("$[0].incident.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].vehicle.licensePlate").value("TEST-12"))
                .andExpect(jsonPath("$[0].vehicle.type.code").value("EPA"))
                .andExpect(jsonPath("$[0].station.name").value("Gerland"));
    }

    @Test
    void theCrewIsCompleteOnceEveryoneAccepts() throws Exception {
        dispatchLadder();

        respond("camille", alertOf(camilleId), "ACCEPTED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.respondedAt").isNotEmpty());
        assertThat(isCrewComplete()).isFalse();
        respond("sacha", alertOf(sachaId), "ACCEPTED").andExpect(status().isOk());

        assertThat(isCrewComplete()).isTrue();
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("MOBILIZED");
        assertThat(dispatch.journal(incidentId)).endsWith("ALERT_ACCEPTED", "ALERT_ACCEPTED", "CREW_COMPLETE");
    }

    @RepeatedTest(5)
    void twoAcceptancesAtTheSameTimeCompleteTheCrewOnce() throws Exception {
        dispatchLadder();
        long camilleAlertId = alertOf(camilleId);
        long sachaAlertId = alertOf(sachaId);

        runTogether(
                () -> respond("camille", camilleAlertId, "ACCEPTED").andExpect(status().isOk()),
                () -> respond("sacha", sachaAlertId, "ACCEPTED").andExpect(status().isOk()));

        assertThat(isCrewComplete()).isTrue();
        assertThat(dispatch.journal(incidentId)).containsOnlyOnce("CREW_COMPLETE");
    }

    @Test
    void aRefusalAlertsTheNextFirefighterOfTheNearestStation() throws Exception {
        dispatchLadder();

        respond("camille", alertOf(camilleId), "DECLINED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));

        assertThat(alerts()).containsExactly("camille DECLINED", "sacha SENT", "noa SENT");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("AVAILABLE");
    }

    @Test
    void anAlertWithoutAnswerAfterTwoMinutesGoesToTheNextFirefighter() throws Exception {
        dispatchLadder();
        long camilleAlertId = alertOf(camilleId);
        assertThat(jdbcClient
                        .sql("SELECT DISTINCT extract(epoch FROM expires_at - sent_at)::integer FROM alert")
                        .query(Integer.class)
                        .single())
                .isEqualTo(120);

        expire(camilleAlertId);

        assertThat(alerts()).containsExactly("camille EXPIRED", "sacha SENT", "noa SENT");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("AVAILABLE");
        assertThat(dispatch.journal(incidentId)).endsWith("ALERT_EXPIRED", "ALERT_SENT");
        respond("camille", camilleAlertId, "ACCEPTED")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALERT_EXPIRED"));
    }

    @Test
    void theOperatorIsWarnedWhenNobodyIsLeft() throws Exception {
        declineAsEveryoneExceptAlix();

        assertThat(alerts()).containsExactly("camille DECLINED", "sacha DECLINED", "noa DECLINED", "alix SENT");
        assertThat(dispatch.journal(incidentId)).endsWith("ALERT_DECLINED", "NO_FIREFIGHTER_AVAILABLE");
        assertThat(firefighters.statusOf(alixId)).isEqualTo("ALERTED");
    }

    @Test
    void refusesASecondAnswerAndTheAlertOfSomeoneElse() throws Exception {
        dispatchLadder();
        long camilleAlertId = alertOf(camilleId);
        respond("camille", camilleAlertId, "ACCEPTED");

        respond("camille", camilleAlertId, "DECLINED")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALERT_ALREADY_HANDLED"));
        respond("sacha", camilleAlertId, "ACCEPTED").andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/me/alerts/" + camilleAlertId).with(signedInAs("sacha")))
                .andExpect(status().isNotFound());
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("MOBILIZED");
    }

    @Test
    void cancellingBeforeTheDepartureReleasesEveryone() throws Exception {
        long interventionId = dispatchLadder();
        respond("camille", alertOf(camilleId), "ACCEPTED");

        cancel(interventionId);

        assertThat(alerts()).containsExactly("camille ACCEPTED", "sacha CANCELLED");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("AVAILABLE");
        assertThat(firefighters.statusOf(sachaId)).isEqualTo("AVAILABLE");
        assertThat(jdbcClient
                        .sql("SELECT count(*) FROM crew_member WHERE released_at IS NULL")
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    @Test
    void theCrewOfAVehicleOnItsWayStaysMobilizedUntilItIsBack() throws Exception {
        long interventionId = dispatchLadder();
        respond("camille", alertOf(camilleId), "ACCEPTED");
        jdbcClient.sql("UPDATE vehicle SET status = 'EN_ROUTE'").update();
        jdbcClient.sql("UPDATE vehicle_assignment SET status = 'EN_ROUTE'").update();

        cancel(interventionId);

        assertThat(alerts()).containsExactly("camille ACCEPTED", "sacha CANCELLED");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("MOBILIZED");
        assertThat(firefighters.statusOf(sachaId)).isEqualTo("AVAILABLE");
    }

    @RepeatedTest(10)
    void anAnswerAndACancellationAtTheSameTimeLeaveNobodyMobilized() throws Exception {
        long interventionId = dispatchLadder();
        long camilleAlertId = alertOf(camilleId);

        runTogether(() -> respond("camille", camilleAlertId, "ACCEPTED"), () -> cancel(interventionId));

        assertThat(firefighters.statusOf(camilleId)).isEqualTo("AVAILABLE");
        assertThat(firefighters.statusOf(sachaId)).isEqualTo("AVAILABLE");
    }

    @Test
    void theOperatorSendsTheAlertsAgain() throws Exception {
        declineAsEveryoneExceptAlix();
        long assignmentId = findAssignment();
        readCrews()
                .andExpect(jsonPath("$[0].typeCode").value("EPA"))
                .andExpect(jsonPath("$[0].minimumSize").value(2))
                .andExpect(jsonPath("$[0].pendingAlertCount").value(1))
                .andExpect(jsonPath("$[0].missingFirefighterCount").value(1));

        decide(assignmentId, "alert-rounds", "{\"alertRound\": 0}").andExpect(status().isNoContent());

        assertThat(alerts()).endsWith("alix SENT", "camille SENT");
        assertThat(dispatch.journal(incidentId)).endsWith("ALERTS_RESENT", "ALERT_SENT");
        readCrews().andExpect(jsonPath("$[0].missingFirefighterCount").value(0));
        decide(assignmentId, "alert-rounds", "{\"alertRound\": 0}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CREW_CHANGED"));
    }

    @Test
    void theOperatorAcceptsAReducedCrew() throws Exception {
        declineAsEveryoneExceptAlix();
        long assignmentId = findAssignment();
        decide(assignmentId, "reduced-crew", "").andExpect(status().isConflict());
        respond("alix", alertOf("alix"), "ACCEPTED").andExpect(status().isOk());

        decide(assignmentId, "reduced-crew", "").andExpect(status().isNoContent());

        readCrews()
                .andExpect(jsonPath("$[0].complete").value(true))
                .andExpect(jsonPath("$[0].missingFirefighterCount").value(0))
                .andExpect(jsonPath("$[0].members.length()").value(1))
                .andExpect(jsonPath("$[0].members[0].firstName").value("alix"));
        assertThat(dispatch.journal(incidentId)).endsWith("REDUCED_CREW_ACCEPTED");
        decide(assignmentId, "reduced-crew", "").andExpect(status().isConflict());
    }

    @Test
    void notifiesEveryPhoneOfAnAlertedFirefighterAndForgetsTheObsoleteOnes() throws Exception {
        for (String phone : List.of("phone-of-camille", "old-phone")) {
            jdbcClient
                    .sql(
                            "INSERT INTO fcm_token (user_account_id, token, platform) VALUES (:camille, :phone, 'ANDROID')")
                    .param("camille", camilleId)
                    .param("phone", phone)
                    .update();
        }
        when(phoneNotifier.send(any(), any())).thenReturn(new DeliveryReport("UNREGISTERED", Set.of("old-phone")));

        dispatchLadder();

        verify(phoneNotifier, timeout(5000))
                .send(
                        new PushNotification(NotificationType.ALERT, alertOf(camilleId)),
                        List.of("phone-of-camille", "old-phone"));
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(readNotifications())
                        .containsExactlyInAnyOrder("camille 2 UNREGISTERED", "sacha 0 none"));
        assertThat(jdbcClient
                        .sql("SELECT token FROM fcm_token")
                        .query(String.class)
                        .list())
                .containsExactly("phone-of-camille");
    }

    @Test
    void followsTheCrewFromAnIncompleteDepartureToTheReturn() throws Exception {
        dispatchLadder();
        respond("camille", alertOf(camilleId), "ACCEPTED");

        receiveStatus(VehicleStatusCode.EN_ROUTE);

        assertThat(dispatch.journal(incidentId)).contains("CREW_INCOMPLETE_AT_DEPARTURE");
        readCrews()
                .andExpect(jsonPath("$[0].departed").value(true))
                .andExpect(jsonPath("$[0].complete").value(false));

        receiveStatus(VehicleStatusCode.ON_SITE);
        receiveStatus(VehicleStatusCode.WORK_COMPLETED);
        assertThat(alerts()).containsExactly("camille ACCEPTED", "sacha CANCELLED");
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("MOBILIZED");
        assertThat(firefighters.statusOf(sachaId)).isEqualTo("AVAILABLE");

        receiveStatus(VehicleStatusCode.AVAILABLE_AT_STATION);
        assertThat(firefighters.statusOf(camilleId)).isEqualTo("AVAILABLE");
    }

    private void receiveStatus(VehicleStatusCode statusCode) {
        frameCount++;
        Instant sentAt = Instant.parse("2026-12-09T14:30:00Z").plusSeconds(10L * frameCount);
        int interventionRadioNumber = jdbcClient
                .sql("SELECT radio_number FROM intervention WHERE incident_id = :incidentId")
                .param("incidentId", incidentId)
                .query(Integer.class)
                .single();
        StatusData statusData = new StatusData(sentAt, interventionRadioNumber, statusCode);
        receiveFrameUseCase.execute(new FrameEncoder().encode(new Frame(12, frameCount, statusData)), sentAt);
    }

    private boolean areNotificationsRecorded() {
        return jdbcClient
                .sql("SELECT (SELECT count(*) FROM push_notification) = (SELECT count(*) FROM alert)")
                .query(Boolean.class)
                .single();
    }

    private List<String> readNotifications() {
        return jdbcClient.sql("""
                        SELECT user_account.username || ' ' || token_count || ' ' || coalesce(result, 'none')
                          FROM push_notification
                          JOIN user_account ON user_account.id = push_notification.user_account_id
                        """).query(String.class).list();
    }

    private void declineAsEveryoneExceptAlix() throws Exception {
        dispatchLadder();
        for (String username : List.of("camille", "sacha", "noa")) {
            respond(username, alertOf(username), "DECLINED").andExpect(status().isOk());
        }
    }

    private long findAssignment() {
        return jdbcClient
                .sql("SELECT id FROM vehicle_assignment")
                .query(Long.class)
                .single();
    }

    private ResultActions readCrews() throws Exception {
        return mockMvc.perform(
                        get("/api/v1/vehicle-crews").param("status", "ACTIVE").with(tokenWithRole("operator")))
                .andExpect(status().isOk());
    }

    private ResultActions decide(long assignmentId, String decision, String body) throws Exception {
        return mockMvc.perform(post("/api/v1/vehicle-crews/{assignmentId}/{decision}", assignmentId, decision)
                .with(tokenWithRole("operator"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long dispatchLadder() throws Exception {
        long proposalId = dispatch.createProposal(incidentId, ladderId);
        mockMvc.perform(post("/api/v1/interventions/{interventionId}/validation", proposalId)
                        .with(tokenWithRole("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0, \"vehicleIds\": [%d]}".formatted(ladderId)))
                .andExpect(status().isNoContent());
        return proposalId;
    }

    private ResultActions cancel(long interventionId) throws Exception {
        return mockMvc.perform(post("/api/v1/interventions/{interventionId}/cancellation", interventionId)
                        .with(tokenWithRole("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 1}"))
                .andExpect(status().isNoContent());
    }

    private ResultActions respond(String username, long alertId, String response) throws Exception {
        return mockMvc.perform(post("/api/v1/me/alerts/{alertId}/response", alertId)
                .with(signedInAs(username))
                .header("Idempotency-Key", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"response\": \"%s\"}".formatted(response)));
    }

    private void expire(long alertId) {
        jdbcClient
                .sql("UPDATE alert SET expires_at = now() - interval '1 second' WHERE id = :alertId")
                .param("alertId", alertId)
                .update();
        expireAlertsUseCase.execute();
    }

    @SafeVarargs
    private static void runTogether(Callable<ResultActions>... requests) throws Exception {
        try (var executor = Executors.newFixedThreadPool(requests.length)) {
            for (Future<ResultActions> answer : executor.invokeAll(Arrays.asList(requests))) {
                answer.get();
            }
        }
    }

    private List<String> alerts() {
        return jdbcClient.sql("""
                        SELECT user_account.username || ' ' || alert.status
                          FROM alert JOIN user_account ON user_account.id = alert.firefighter_id
                         ORDER BY alert.rank
                        """).query(String.class).list();
    }

    private long alertOf(long firefighterId) {
        return jdbcClient
                .sql("SELECT id FROM alert WHERE firefighter_id = :firefighterId")
                .param("firefighterId", firefighterId)
                .query(Long.class)
                .single();
    }

    private long alertOf(String username) {
        return jdbcClient.sql("""
                        SELECT alert.id FROM alert JOIN user_account ON user_account.id = alert.firefighter_id
                         WHERE user_account.username = :username
                        """).param("username", username).query(Long.class).single();
    }

    private boolean isCrewComplete() {
        return jdbcClient
                .sql("SELECT crew_complete_at IS NOT NULL FROM vehicle_assignment")
                .query(Boolean.class)
                .single();
    }
}
