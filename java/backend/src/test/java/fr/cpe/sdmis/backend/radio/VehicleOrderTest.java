package fr.cpe.sdmis.backend.radio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import fr.cpe.sdmis.backend.DatabaseContainerConfiguration;
import fr.cpe.sdmis.backend.intervention.DispatchScenario;
import fr.cpe.sdmis.backend.intervention.model.InterventionChangedException;
import fr.cpe.sdmis.backend.intervention.usecase.CancelInterventionUseCase;
import fr.cpe.sdmis.backend.intervention.usecase.ValidateProposalUseCase;
import fr.cpe.sdmis.backend.radio.model.UnansweredOrder;
import fr.cpe.sdmis.backend.radio.model.VehicleOrderType;
import fr.cpe.sdmis.backend.radio.usecase.FailOverdueOrdersUseCase;
import fr.cpe.sdmis.backend.radio.usecase.ListUnansweredOrdersUseCase;
import fr.cpe.sdmis.backend.radio.usecase.ReceiveFrameUseCase;
import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.CancellationData;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameData;
import fr.cpe.sdmis.common.frame.FrameDecoder;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import fr.cpe.sdmis.common.frame.MissionOrderData;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(DatabaseContainerConfiguration.class)
class VehicleOrderTest {

    private static final int RADIO_ID = 11;
    private static final Instant NOW = Instant.parse("2026-12-09T14:30:00Z");

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ValidateProposalUseCase validateProposalUseCase;

    @Autowired
    private CancelInterventionUseCase cancelInterventionUseCase;

    @Autowired
    private ReceiveFrameUseCase receiveFrameUseCase;

    @Autowired
    private FailOverdueOrdersUseCase failOverdueOrdersUseCase;

    @Autowired
    private ListUnansweredOrdersUseCase listUnansweredOrdersUseCase;

    private DispatchScenario scenario;
    private long vehicleId;
    private long incidentId;
    private long interventionId;

    @BeforeEach
    void createProposal() {
        when(jwtDecoder.decode(anyString()))
                .thenAnswer(invocation -> Jwt.withTokenValue("token")
                        .header("alg", "none")
                        .subject("subject")
                        .claim("realm_access", Map.of("roles", List.of(invocation.<String>getArgument(0))))
                        .build());
        scenario = new DispatchScenario(jdbcClient);
        scenario.createStationAndOperator();
        vehicleId = scenario.createVehicle(RADIO_ID, "FPT");
        incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        interventionId = scenario.createProposal(incidentId, vehicleId);
    }

    @AfterEach
    void deleteEverything() {
        scenario.deleteEverything();
    }

    @Test
    void sendsTheOrderUntilTheVehicleAcknowledgesIt() throws Exception {
        GatewayClient gateway = new GatewayClient(port, "gateway");
        dispatch();

        Map<String, Object> command = JsonPath.read(gateway.nextMessage(), "$");
        Frame order = decode(command);
        assertThat(command).containsEntry("type", "SEND").containsEntry("retry", true);
        assertThat(order.radioId()).isEqualTo(RADIO_ID);
        assertThat(order.data()).isInstanceOfSatisfying(MissionOrderData.class, missionOrder -> {
            assertThat(missionOrder.interventionRadioNumber()).isEqualTo(interventionRadioNumber());
            assertThat(missionOrder.severity()).isEqualTo(2);
            assertThat(missionOrder.coordinates().lat()).isEqualTo(45.75);
        });

        receive(1, new AckData(order.sequence()));
        receive(2, new AckData(order.sequence()));

        assertThat(gateway.nextMessage()).isEqualTo("{\"type\":\"STOP\",\"id\":%s}".formatted(command.get("id")));
        assertThat(orderStatuses()).containsExactly("ACKNOWLEDGED");
        assertThat(scenario.journal(incidentId))
                .containsExactly("INTERVENTION_VALIDATED", "MISSION_ORDER_ACKNOWLEDGED");
        assertThat(jdbcClient
                        .sql("SELECT mission_order_acknowledged_at IS NOT NULL FROM vehicle_assignment")
                        .query(Boolean.class)
                        .single())
                .isTrue();
        gateway.close();
    }

    @Test
    void warnsTheControlRoomWhenTheGatewayGivesUp() throws Exception {
        GatewayClient gateway = new GatewayClient(port, "gateway");
        dispatch();
        Map<String, Object> command = JsonPath.read(gateway.nextMessage(), "$");

        gateway.send("not json");
        gateway.send("{\"type\":\"UNKNOWN\"}");
        gateway.send("{\"type\":\"RESULT\",\"id\":%s,\"status\":\"ABANDONED\",\"emissionCount\":4}"
                .formatted(command.get("id")));
        waitForFailure();

        assertThat(listUnansweredOrdersUseCase.execute())
                .containsExactly(
                        new UnansweredOrder(vehicleId, RADIO_ID, "FPT", incidentId, VehicleOrderType.MISSION_ORDER));
        assertThat(jdbcClient
                        .sql("SELECT emission_count FROM sent_frame")
                        .query(Integer.class)
                        .single())
                .isEqualTo(4);

        receive(1, new AckData(decode(command).sequence()));

        assertThat(listUnansweredOrdersUseCase.execute()).isEmpty();
        gateway.close();
    }

    @Test
    void warnsTheControlRoomOnceWithoutGateway() {
        dispatch();
        failOverdueOrdersUseCase.execute();
        assertThat(orderStatuses()).containsExactly("PENDING");

        expireOrders();
        failOverdueOrdersUseCase.execute();
        failOverdueOrdersUseCase.execute();

        assertThat(orderStatuses()).containsExactly("FAILED");
        assertThat(scenario.journal(incidentId)).containsExactly("INTERVENTION_VALIDATED", "MISSION_ORDER_FAILED");
    }

    @Test
    void sendsWaitingOrdersToANewConnectionWhichReplacesTheOldOne() throws Exception {
        dispatch();

        GatewayClient firstGateway = new GatewayClient(port, "gateway");
        String firstMessage = firstGateway.nextMessage();
        GatewayClient secondGateway = new GatewayClient(port, "gateway");

        assertThat(firstMessage).contains("SEND");
        assertThat(secondGateway.nextMessage()).isEqualTo(firstMessage);
        assertThat(firstGateway.closeStatus().getCode()).isEqualTo(4000);
        secondGateway.close();
    }

    @Test
    void acknowledgesEveryStatusEvenRepeated() throws Exception {
        GatewayClient gateway = new GatewayClient(port, "gateway");
        StatusData status = new StatusData(NOW, 0, VehicleStatusCode.AVAILABLE_AT_STATION);

        receive(7, status);
        receive(7, status);

        for (int expectedSequence = 0; expectedSequence < 2; expectedSequence++) {
            Map<String, Object> command = JsonPath.read(gateway.nextMessage(), "$");
            assertThat(command).containsEntry("id", null).containsEntry("retry", false);
            assertThat(decode(command)).isEqualTo(new Frame(RADIO_ID, expectedSequence, new AckData(7)));
        }
        gateway.close();
    }

    @Test
    void cancelsAnInterventionBeforeTheDeparture() throws Exception {
        dispatch();
        GatewayClient gateway = new GatewayClient(port, "gateway");
        Map<String, Object> missionOrder = JsonPath.read(gateway.nextMessage(), "$");

        cancelInterventionUseCase.execute(interventionId, 1, DispatchScenario.OPERATOR_SUBJECT);

        assertThat(gateway.nextMessage()).isEqualTo("{\"type\":\"STOP\",\"id\":%s}".formatted(missionOrder.get("id")));
        assertThat(decode(JsonPath.read(gateway.nextMessage(), "$")).data())
                .isEqualTo(new CancellationData(interventionRadioNumber()));
        assertThat(scenario.statusOf("intervention", interventionId)).isEqualTo("CANCELLED");
        assertThat(scenario.statusOf("incident", incidentId)).isEqualTo("AWAITING_VALIDATION");
        assertThat(scenario.statusOf("vehicle", vehicleId)).isEqualTo("AVAILABLE");
        assertThat(scenario.assignments(interventionId)).containsExactly("11 CANCELLED");

        expireOrders();
        failOverdueOrdersUseCase.execute();

        assertThat(listUnansweredOrdersUseCase.execute())
                .extracting(UnansweredOrder::vehicleId, UnansweredOrder::orderType)
                .containsExactly(tuple(vehicleId, VehicleOrderType.CANCELLATION));
        gateway.close();
    }

    @Test
    void aVehicleAlreadyOnTheRoadReturns() {
        dispatch();
        jdbcClient.sql("UPDATE vehicle SET status = 'EN_ROUTE'").update();
        jdbcClient.sql("UPDATE vehicle_assignment SET status = 'EN_ROUTE'").update();

        cancelInterventionUseCase.execute(interventionId, 1, DispatchScenario.OPERATOR_SUBJECT);

        assertThat(scenario.statusOf("vehicle", vehicleId)).isEqualTo("RETURNING");
        assertThat(scenario.assignments(interventionId)).containsExactly("11 RETURNING");
        assertThat(scenario.statusOf("intervention", interventionId)).isEqualTo("CANCELLED");
    }

    @Test
    void refusesToCancelTwiceOrOnceOnSite() {
        dispatch();
        jdbcClient.sql("UPDATE intervention SET status = 'ON_SITE'").update();
        assertThatThrownBy(() -> cancel(1)).isInstanceOf(InterventionChangedException.class);

        jdbcClient.sql("UPDATE intervention SET status = 'DISPATCHED'").update();
        assertThatThrownBy(() -> cancel(0)).isInstanceOf(InterventionChangedException.class);
        cancel(1);
        assertThatThrownBy(() -> cancel(2)).isInstanceOf(InterventionChangedException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator", "firefighter", "simulation"})
    void onlyTheGatewayMayConnect(String keycloakRole) {
        assertThatThrownBy(() -> new GatewayClient(port, keycloakRole)).hasStackTraceContaining("403");
    }

    @Test
    void theGatewayNeedsAToken() {
        assertThatThrownBy(() -> new GatewayClient(port, null)).hasStackTraceContaining("401");
    }

    private void dispatch() {
        validateProposalUseCase.execute(interventionId, 0, Set.of(vehicleId), DispatchScenario.OPERATOR_SUBJECT);
    }

    private void cancel(int version) {
        cancelInterventionUseCase.execute(interventionId, version, DispatchScenario.OPERATOR_SUBJECT);
    }

    private void receive(int sequence, FrameData frameData) {
        receiveFrameUseCase.execute(new FrameEncoder().encode(new Frame(RADIO_ID, sequence, frameData)), NOW);
    }

    private void expireOrders() {
        jdbcClient
                .sql("UPDATE sent_frame SET deadline_at = now() - interval '1 second'")
                .update();
    }

    private void waitForFailure() throws InterruptedException {
        for (int attempt = 0; attempt < 50 && !orderStatuses().equals(List.of("FAILED")); attempt++) {
            Thread.sleep(100);
        }
        assertThat(orderStatuses()).containsExactly("FAILED");
    }

    private List<String> orderStatuses() {
        return jdbcClient
                .sql("SELECT CASE status WHEN 'SENT' THEN 'PENDING' ELSE status END FROM sent_frame ORDER BY id")
                .query(String.class)
                .list();
    }

    private int interventionRadioNumber() {
        return jdbcClient
                .sql("SELECT radio_number FROM intervention WHERE id = :id")
                .param("id", interventionId)
                .query(Integer.class)
                .single();
    }

    private static Frame decode(Map<String, Object> command) {
        return new FrameDecoder().decode(Base64.getDecoder().decode((String) command.get("frame")));
    }
}
