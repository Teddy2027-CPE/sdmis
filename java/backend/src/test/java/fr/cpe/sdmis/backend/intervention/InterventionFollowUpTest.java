package fr.cpe.sdmis.backend.intervention;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.usecase.CancelInterventionUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.ValidateProposalUseCase;
import fr.cpe.sdmis.backend.radio.usecase.ReceiveFrameUseCase;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@RecordApplicationEvents
class InterventionFollowUpTest {

    private static final int FIRE_ENGINE_RADIO_ID = 11;
    private static final int LADDER_RADIO_ID = 12;
    private static final Instant START = Instant.parse("2026-12-09T14:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ValidateProposalUseCase validateProposalUseCase;

    @Autowired
    private CancelInterventionUseCase cancelInterventionUseCase;

    @Autowired
    private ReceiveFrameUseCase receiveFrameUseCase;

    @Autowired
    private ApplicationEvents applicationEvents;

    private DispatchScenario scenario;
    private long fireEngineId;
    private long ladderId;
    private long incidentId;
    private long interventionId;
    private int sequence;

    @BeforeEach
    void createProposal() {
        scenario = new DispatchScenario(jdbcClient);
        scenario.createStationAndOperator();
        fireEngineId = scenario.createVehicle(FIRE_ENGINE_RADIO_ID, "FPT");
        ladderId = scenario.createVehicle(LADDER_RADIO_ID, "EPA");
        incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        interventionId = scenario.createProposal(incidentId, fireEngineId, ladderId);
    }

    @Test
    void followsAnInterventionUntilTheClosure() throws Exception {
        dispatch(fireEngineId, ladderId);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);
        assertStatuses("IN_PROGRESS", "11 EN_ROUTE", "12 DISPATCHED");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("EN_ROUTE");

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.ON_SITE);
        receive(LADDER_RADIO_ID, VehicleStatusCode.EN_ROUTE);
        assertStatuses("ON_SITE", "11 ON_SITE", "12 EN_ROUTE");

        receive(LADDER_RADIO_ID, VehicleStatusCode.ON_SITE);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.WORK_COMPLETED);
        assertStatuses("ON_SITE", "11 RETURNING", "12 ON_SITE");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("IN_PROGRESS");
        close(incidentVersion())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INCIDENT_CHANGED"));

        receive(LADDER_RADIO_ID, VehicleStatusCode.WORK_COMPLETED);
        assertStatuses("COMPLETED", "11 RETURNING", "12 RETURNING");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("RESOLVED");

        close(incidentVersion()).andExpect(status().isNoContent());
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("CLOSED");
        assertThat(jdbcClient
                        .sql("SELECT closing_note FROM incident WHERE id = :id AND closed_by IS NOT NULL")
                        .param("id", incidentId)
                        .query(String.class)
                        .single())
                .isEqualTo("Feu éteint");
        close(incidentVersion()).andExpect(status().isConflict());

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.AVAILABLE_AT_STATION);
        assertStatuses("COMPLETED", "11 COMPLETED", "12 RETURNING");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("AVAILABLE");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("CLOSED");
        assertThat(scenario.journal(incidentId))
                .containsExactly(
                        "INTERVENTION_VALIDATED",
                        "DEPARTED",
                        "ARRIVED",
                        "DEPARTED",
                        "ARRIVED",
                        "WORK_COMPLETED",
                        "WORK_COMPLETED",
                        "INCIDENT_RESOLVED",
                        "INCIDENT_CLOSED",
                        "RETURNED_TO_STATION");
    }

    @Test
    void announcesEachStep() {
        dispatch(fireEngineId);
        applicationEvents.clear();

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);
        assertThat(applicationEvents.stream(InterventionChanged.class))
                .containsExactly(new InterventionChanged(interventionId, incidentId));
        assertThat(applicationEvents.stream(IncidentChanged.class)).isEmpty();

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.ON_SITE);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.WORK_COMPLETED);
        assertThat(applicationEvents.stream(IncidentChanged.class)).containsExactly(new IncidentChanged(incidentId));
    }

    @Test
    void listsTheScheduleOfEachVehicle() throws Exception {
        listDispatched().andExpect(jsonPath("$.length()").value(0));
        dispatch(fireEngineId);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);

        listDispatched()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].incidentId").value(incidentId))
                .andExpect(jsonPath("$[0].status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[0].vehicles.length()").value(1))
                .andExpect(jsonPath("$[0].vehicles[0].radioId").value(FIRE_ENGINE_RADIO_ID))
                .andExpect(jsonPath("$[0].vehicles[0].departedAt").value("2026-12-09T14:30:10Z"))
                .andExpect(jsonPath("$[0].vehicles[0].arrivedAt").isEmpty());
    }

    @Test
    void aForgottenButtonDoesNotBlockTheFollowUp() {
        dispatch(fireEngineId);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.WORK_COMPLETED);

        assertStatuses("COMPLETED", "11 RETURNING");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("RESOLVED");
    }

    @Test
    void aVehicleNeverGoesBackToAnEarlierStep() {
        dispatch(fireEngineId);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.ON_SITE);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);

        assertStatuses("ON_SITE", "11 ON_SITE");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("ON_SITE");
    }

    @Test
    void aDispatchedVehicleStaysDispatchedUntilItLeaves() {
        dispatch(fireEngineId);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.AVAILABLE_AT_STATION, 0);

        assertStatuses("DISPATCHED", "11 DISPATCHED");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("DISPATCHED");
    }

    @Test
    void aStatusOfAnotherInterventionIsIgnoredAndRecorded() {
        dispatch(fireEngineId);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE, radioNumber() + 1);

        assertStatuses("DISPATCHED", "11 DISPATCHED");
        assertThat(scenario.journal(incidentId)).containsExactly("INTERVENTION_VALIDATED", "INCONSISTENT_FRAME");
    }

    @Test
    void aBrokenDownVehicleLeavesTheIncidentToDispatchAgain() {
        dispatch(fireEngineId);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.UNAVAILABLE, 0);

        assertStatuses("CANCELLED", "11 INTERRUPTED");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("UNAVAILABLE");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("AWAITING_VALIDATION");
        assertThat(scenario.journal(incidentId))
                .containsExactly("INTERVENTION_VALIDATED", "DEPARTED", "VEHICLE_BROKEN_DOWN");
    }

    @Test
    void aVehicleCancelledOnTheRoadComesBackAvailable() {
        dispatch(fireEngineId);
        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.EN_ROUTE);
        int version = jdbcClient
                .sql("SELECT version FROM intervention WHERE id = :id")
                .param("id", interventionId)
                .query(Integer.class)
                .single();
        cancelInterventionUseCase.execute(interventionId, version, DispatchScenario.OPERATOR_SUBJECT);

        receive(FIRE_ENGINE_RADIO_ID, VehicleStatusCode.AVAILABLE_AT_STATION);

        assertStatuses("CANCELLED", "11 COMPLETED");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("AVAILABLE");
    }

    @Test
    void cancelsAFalseAlarmWithItsProposal() throws Exception {
        cancel(0, "Doublon").andExpect(status().isNoContent());

        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("CANCELLED");
        assertStatuses("CANCELLED", "11 REMOVED", "12 REMOVED");
        assertThat(scenario.journal(incidentId)).containsExactly("PROPOSAL_CANCELLED", "INCIDENT_CANCELLED");
        assertThat(applicationEvents.stream(IncidentChanged.class)).containsExactly(new IncidentChanged(incidentId));
    }

    @Test
    void refusesToCancelAnIncidentAlreadyDispatched() throws Exception {
        dispatch(fireEngineId);

        cancel(incidentVersion(), "Doublon")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INCIDENT_CHANGED"));
    }

    @Test
    void refusesACancellationWithoutReason() throws Exception {
        cancel(0, "  ").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"closure", "cancellation"})
    void refusesAnUnknownIncident(String action) throws Exception {
        send("/api/v1/incidents/0/" + action, "{\"version\": 0, \"reason\": \"Doublon\"}", "operator")
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"closure", "cancellation"})
    void isReservedToTheOperators(String action) throws Exception {
        send(
                        "/api/v1/incidents/" + incidentId + "/" + action,
                        "{\"version\": 0, \"reason\": \"Doublon\"}",
                        "administrator")
                .andExpect(status().isForbidden());
    }

    private void dispatch(Long... vehicleIds) {
        validateProposalUseCase.execute(interventionId, 0, Set.of(vehicleIds), DispatchScenario.OPERATOR_SUBJECT);
        if (vehicleIds.length == 1) {
            jdbcClient
                    .sql("DELETE FROM vehicle_assignment WHERE status = 'REMOVED'")
                    .update();
            jdbcClient
                    .sql("DELETE FROM incident_event WHERE type = 'VEHICLE_REMOVED'")
                    .update();
        }
    }

    private void receive(int radioId, VehicleStatusCode statusCode) {
        receive(radioId, statusCode, radioNumber());
    }

    private void receive(int radioId, VehicleStatusCode statusCode, int interventionRadioNumber) {
        sequence++;
        Instant sentAt = START.plusSeconds(10L * sequence);
        StatusData statusData = new StatusData(sentAt, interventionRadioNumber, statusCode);
        receiveFrameUseCase.execute(new FrameEncoder().encode(new Frame(radioId, sequence, statusData)), sentAt);
    }

    private void assertStatuses(String interventionStatus, String... assignments) {
        assertThat(scenario.statusOf("intervention", interventionId)).isEqualTo(interventionStatus);
        assertThat(scenario.assignments(interventionId)).containsExactly(assignments);
    }

    private int radioNumber() {
        return jdbcClient
                .sql("SELECT radio_number FROM intervention WHERE id = :id")
                .param("id", interventionId)
                .query(Integer.class)
                .single();
    }

    private int incidentVersion() {
        return jdbcClient
                .sql("SELECT version FROM incident WHERE id = :id")
                .param("id", incidentId)
                .query(Integer.class)
                .single();
    }

    private ResultActions listDispatched() throws Exception {
        return mockMvc.perform(get("/api/v1/dispatched-interventions").with(tokenWithRole("operator")));
    }

    private ResultActions close(int version) throws Exception {
        return send(
                "/api/v1/incidents/" + incidentId + "/closure",
                "{\"version\": %d, \"note\": \"Feu éteint\"}".formatted(version),
                "operator");
    }

    private ResultActions cancel(int version, String reason) throws Exception {
        return send(
                "/api/v1/incidents/" + incidentId + "/cancellation",
                "{\"version\": %d, \"reason\": \"%s\"}".formatted(version, reason),
                "operator");
    }

    private ResultActions send(String path, String content, String role) throws Exception {
        return mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(content)
                .with(tokenWithRole(role)));
    }
}
