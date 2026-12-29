package fr.cpe.sdmis.backend.intervention;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.usecase.AnnounceProposalsUseCase;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@RecordApplicationEvents
class ProposalAnnouncementTest {

    private static final String PROPOSALS_PATH = "/api/v1/interventions?status=PROPOSED";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private AnnounceProposalsUseCase announceProposalsUseCase;

    @Autowired
    private ApplicationEvents applicationEvents;

    private long incidentId;
    private long interventionId;

    @BeforeEach
    void createProposal() {
        jdbcClient.sql("""
                INSERT INTO station (name, address, position)
                VALUES ('Gerland', 'Lyon 7e', ST_SetSRID(ST_MakePoint(4.833, 45.73), 4326))
                """).update();
        jdbcClient.sql("""
                INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id)
                SELECT 11, 'TEST-11', vehicle_type.id, station.id
                  FROM vehicle_type, station WHERE vehicle_type.code = 'FPT' AND station.name = 'Gerland'
                """).update();
        jdbcClient.sql("""
                INSERT INTO user_account (keycloak_sub, username, last_name, first_name)
                VALUES ('user', 'operator-test', 'Test', 'Operator')
                """).update();
        incidentId = jdbcClient.sql("""
                INSERT INTO incident
                  (incident_type_id, severity, processed_severity, status, position, occurred_at, reported_by)
                SELECT incident_type.id, 2, 2, 'AWAITING_VALIDATION', ST_SetSRID(ST_MakePoint(4.85, 45.75), 4326), now(),
                       user_account.id
                  FROM incident_type, user_account
                 WHERE incident_type.code = 'HOUSE_FIRE' AND user_account.username = 'operator-test'
                RETURNING id
                """).query(Long.class).single();
        interventionId = jdbcClient
                .sql("""
                        INSERT INTO intervention
                          (incident_id, status, mode, reason, proposed_firefighter_count, missing_resources)
                        VALUES (:incidentId, 'PROPOSED', 'AUTO', 'INITIAL', 4, '{"v": 1, "EPA": 1}')
                        RETURNING id
                        """)
                .param("incidentId", incidentId)
                .query(Long.class)
                .single();
        jdbcClient.sql("""
                        INSERT INTO vehicle_assignment
                          (intervention_id, vehicle_id, station_id, status, distance_m, proposal_rank)
                        SELECT :interventionId, id, station_id, 'PROPOSED', 2600, 1 FROM vehicle WHERE radio_id = 11
                        """).param("interventionId", interventionId).update();
    }

    @Test
    void announcesEachProposalOnce() {
        announceProposalsUseCase.execute();
        announceProposalsUseCase.execute();

        List<String> journal = jdbcClient
                .sql("SELECT type FROM incident_event WHERE intervention_id = :interventionId ORDER BY id")
                .param("interventionId", interventionId)
                .query(String.class)
                .list();
        assertThat(journal).containsExactly("PROPOSAL_COMPUTED", "PROPOSAL_INCOMPLETE");
        assertThat(applicationEvents.stream(InterventionChanged.class))
                .containsExactly(new InterventionChanged(interventionId, incidentId));
        assertThat(applicationEvents.stream(IncidentChanged.class)).containsExactly(new IncidentChanged(incidentId));
    }

    @Test
    void listsTheProposalsAwaitingValidation() throws Exception {
        mockMvc.perform(get(PROPOSALS_PATH).with(tokenWithRole("operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].incidentId").value(incidentId))
                .andExpect(jsonPath("$[0].firefighterCount").value(4))
                .andExpect(jsonPath("$[0].vehicles[0].radioId").value(11))
                .andExpect(jsonPath("$[0].vehicles[0].typeCode").value("FPT"))
                .andExpect(jsonPath("$[0].vehicles[0].distanceMeters").value(2600))
                .andExpect(jsonPath("$[0].missingVehicles[0].vehicleTypeCode").value("EPA"))
                .andExpect(jsonPath("$[0].missingVehicles[0].quantity").value(1));
    }

    @Test
    void firefightersCannotReadTheProposals() throws Exception {
        mockMvc.perform(get(PROPOSALS_PATH).with(tokenWithRole("firefighter"))).andExpect(status().isForbidden());
    }
}
