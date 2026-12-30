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
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
class InterventionDispatchApiTest {

    private static final String INTERVENTIONS_PATH = "/api/v1/interventions";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ApplicationEvents applicationEvents;

    private DispatchScenario scenario;
    private long fireEngineId;
    private long ladderId;
    private long ambulanceId;
    private long utilityVehicleId;

    @BeforeEach
    void createVehicles() {
        scenario = new DispatchScenario(jdbcClient);
        scenario.createStationAndOperator();
        fireEngineId = scenario.createVehicle(11, "FPT");
        ladderId = scenario.createVehicle(12, "EPA");
        ambulanceId = scenario.createVehicle(13, "VSAV");
        utilityVehicleId = scenario.createVehicle(14, "VTU");
    }

    @Test
    void validatesAProposalAsItIs() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long proposalId = scenario.createProposal(incidentId, fireEngineId, ladderId);

        validate(proposalId, 0, fireEngineId, ladderId).andExpect(status().isNoContent());

        assertThat(scenario.statusOf("intervention", proposalId)).isEqualTo("DISPATCHED");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("IN_PROGRESS");
        assertThat(scenario.statusOf("vehicle", fireEngineId)).isEqualTo("DISPATCHED");
        assertThat(scenario.assignments(proposalId)).containsExactly("11 DISPATCHED", "12 DISPATCHED");
        assertThat(scenario.journal(incidentId)).containsExactly("INTERVENTION_VALIDATED");
        assertThat(applicationEvents.stream(VehicleStatusChanged.class))
                .contains(new VehicleStatusChanged(fireEngineId, VehicleStatus.DISPATCHED, 1));
        assertThat(applicationEvents.stream(InterventionChanged.class))
                .containsExactly(new InterventionChanged(proposalId, incidentId));
        assertThat(applicationEvents.stream(IncidentChanged.class)).containsExactly(new IncidentChanged(incidentId));
    }

    @Test
    void validatesAnAdjustedProposal() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long proposalId = scenario.createProposal(incidentId, fireEngineId, ladderId);

        validate(proposalId, 0, fireEngineId, utilityVehicleId).andExpect(status().isNoContent());

        assertThat(scenario.assignments(proposalId))
                .containsExactly("11 DISPATCHED", "12 REMOVED", "14 DISPATCHED override");
        assertThat(scenario.statusOf("vehicle", ladderId)).isEqualTo("AVAILABLE");
        assertThat(scenario.journal(incidentId))
                .containsExactly("VEHICLE_REMOVED", "VEHICLE_ADDED", "INTERVENTION_VALIDATED");
    }

    @Test
    void refusesAProposalAlreadyHandled() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long proposalId = scenario.createProposal(incidentId, fireEngineId);
        validate(proposalId, 0, fireEngineId);

        validate(proposalId, 0, fireEngineId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROPOSAL_ALREADY_HANDLED"));
        reject(proposalId, 0).andExpect(status().isConflict());
    }

    @Test
    void refusesAVehicleEngagedElsewhere() throws Exception {
        long firstProposalId =
                scenario.createProposal(scenario.createHouseFire("AWAITING_VALIDATION"), fireEngineId, ladderId);
        long secondIncidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long secondProposalId = scenario.createProposal(secondIncidentId, fireEngineId, ambulanceId);
        validate(firstProposalId, 0, fireEngineId, ladderId);

        validate(secondProposalId, 0, fireEngineId, ambulanceId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLES_UNAVAILABLE"))
                .andExpect(jsonPath("$.detail")
                        .value("Plus disponible : FPT 11. Rien n'a été envoyé, modifiez votre choix."));

        assertThat(scenario.statusOf("intervention", secondProposalId)).isEqualTo("PROPOSED");
        assertThat(scenario.statusOf("vehicle", ambulanceId)).isEqualTo("AVAILABLE");
    }

    @Test
    void refusesAnUnknownVehicleAnUnknownProposalAndAnEmptyChoice() throws Exception {
        long proposalId = scenario.createProposal(scenario.createHouseFire("AWAITING_VALIDATION"), fireEngineId);

        validate(proposalId, 0, 0L).andExpect(status().isConflict());
        validate(0, 0, fireEngineId).andExpect(status().isNotFound());
        validate(proposalId, 0).andExpect(status().isBadRequest());
    }

    @Test
    void refusesToDispatchByHandWhileAProposalIsOpen() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        scenario.createProposal(incidentId, fireEngineId);

        dispatchManually(incidentId, 0, ladderId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INCIDENT_CHANGED"));
    }

    @Test
    void aRejectedProposalLeavesTheIncidentWaitingForAChoice() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long proposalId = scenario.createProposal(incidentId, fireEngineId);

        reject(proposalId, 0).andExpect(status().isNoContent());

        assertThat(scenario.statusOf("intervention", proposalId)).isEqualTo("REJECTED");
        assertThat(scenario.assignments(proposalId)).containsExactly("11 REMOVED");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("AWAITING_VALIDATION");

        dispatchManually(incidentId, 0, fireEngineId).andExpect(status().isCreated());

        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("IN_PROGRESS");
        assertThat(scenario.journal(incidentId)).containsExactly("INTERVENTION_REJECTED", "INTERVENTION_VALIDATED");
    }

    @Test
    void dispatchesByHandBeforeAnyProposal() throws Exception {
        long incidentId = scenario.createHouseFire("REPORTED");

        dispatchManually(incidentId, 0, fireEngineId, utilityVehicleId).andExpect(status().isCreated());

        long interventionId = jdbcClient
                .sql("SELECT id FROM intervention WHERE mode = 'MANUAL' AND incident_id = :incidentId")
                .param("incidentId", incidentId)
                .query(Long.class)
                .single();
        assertThat(scenario.assignments(interventionId)).containsExactly("11 DISPATCHED", "14 DISPATCHED override");
    }

    @Test
    void refusesToDispatchByHandWhenTheIncidentHasChanged() throws Exception {
        long incidentId = scenario.createHouseFire("REPORTED");

        dispatchManually(incidentId, 3, fireEngineId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INCIDENT_CHANGED"));
        dispatchManually(0, 0, fireEngineId).andExpect(status().isNotFound());
    }

    @Test
    void listsTheAvailableVehiclesWithTheExpectedTypesFirst() throws Exception {
        long incidentId = scenario.createHouseFire("REPORTED");
        validate(scenario.createProposal(scenario.createHouseFire("AWAITING_VALIDATION"), ladderId), 0, ladderId);

        mockMvc.perform(get("/api/v1/incidents/{incidentId}/available-vehicles", incidentId)
                        .with(tokenWithRole("operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].radioId").value(11))
                .andExpect(jsonPath("$[0].compatible").value(true))
                .andExpect(jsonPath("$[0].distanceMeters").isNumber())
                .andExpect(jsonPath("$[1].typeCode").value("VSAV"))
                .andExpect(jsonPath("$[2].typeCode").value("VTU"))
                .andExpect(jsonPath("$[2].compatible").value(false));
        mockMvc.perform(get("/api/v1/incidents/0/available-vehicles").with(tokenWithRole("operator")))
                .andExpect(status().isNotFound());
    }

    private ResultActions validate(long proposalId, int version, Long... vehicleIds) throws Exception {
        return send(INTERVENTIONS_PATH + "/" + proposalId + "/validation", """
                {"version": %d, "vehicleIds": %s}
                """.formatted(
                        version, Arrays.toString(vehicleIds)));
    }

    private ResultActions reject(long proposalId, int version) throws Exception {
        return send(INTERVENTIONS_PATH + "/" + proposalId + "/rejection", """
                {"version": %d}
                """.formatted(version));
    }

    private ResultActions dispatchManually(long incidentId, int incidentVersion, Long... vehicleIds) throws Exception {
        return send(INTERVENTIONS_PATH, """
                {"incidentId": %d, "incidentVersion": %d, "vehicleIds": %s}
                """.formatted(incidentId, incidentVersion, Arrays.toString(vehicleIds)));
    }

    private ResultActions send(String path, String content) throws Exception {
        return mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(content)
                .with(tokenWithRole("operator")));
    }
}
