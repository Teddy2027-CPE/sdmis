package fr.cpe.sdmis.backend.shared.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.jayway.jsonpath.JsonPath;
import fr.cpe.sdmis.backend.DatabaseContainerConfiguration;
import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.usecase.IncidentReport;
import fr.cpe.sdmis.backend.incident.usecase.ReportIncidentUseCase;
import fr.cpe.sdmis.backend.radio.usecase.ReceiveFrameUseCase;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameData;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("demo")
@Import(DatabaseContainerConfiguration.class)
class ControlRoomBroadcastTest {

    private static final String VEHICLES_TOPIC = "/topic/vehicles";
    private static final String INCIDENTS_TOPIC = "/topic/incidents";
    private static final int RADIO_ID = 1;
    private static final Instant NOW = Instant.parse("2026-12-09T14:30:00Z");
    private static final Coordinates BELLECOUR = new Coordinates(45.7578, 4.8320);

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ReceiveFrameUseCase receiveFrameUseCase;

    @Autowired
    private ReportIncidentUseCase reportIncidentUseCase;

    @Autowired
    private JdbcClient jdbcClient;

    private ControlRoomClient controlRoom;

    @BeforeEach
    void openControlRoom() throws Exception {
        when(jwtDecoder.decode(anyString()))
                .thenReturn(Jwt.withTokenValue("token")
                        .header("alg", "none")
                        .subject("subject")
                        .claim("realm_access", Map.of("roles", List.of("operator")))
                        .build());
        controlRoom = ControlRoomClient.connect(port, "token");
    }

    @AfterEach
    void closeControlRoom() {
        controlRoom.disconnect();
    }

    @Test
    void sendsNewPositionsAndStatusesOnly() throws Exception {
        controlRoom.subscribeAndWait(VEHICLES_TOPIC, messagingTemplate);

        receive(1, new PositionData(NOW, BELLECOUR, 50, 90), NOW);
        receive(2, new PositionData(NOW.minusSeconds(10), BELLECOUR, 40, 80), NOW);
        receive(3, new StatusData(NOW, 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW);
        receive(4, new StatusData(NOW.plusSeconds(1), 0, VehicleStatusCode.UNAVAILABLE), NOW.plusSeconds(1));

        Map<String, Object> moved = JsonPath.read(controlRoom.nextMessage(), "$");
        assertThat(moved)
                .containsEntry("type", "VEHICLE_MOVED")
                .containsEntry("coordinates", Map.of("lat", BELLECOUR.lat(), "lon", BELLECOUR.lon()))
                .containsEntry("speedKmh", 50)
                .containsEntry("headingDeg", 90)
                .containsEntry("recordedAt", NOW.toString())
                .containsKey("vehicleId");
        Map<String, Object> statusChanged = JsonPath.read(controlRoom.nextMessage(), "$");
        assertThat(statusChanged)
                .containsEntry("type", "VEHICLE_STATUS_CHANGED")
                .containsEntry("vehicleId", moved.get("vehicleId"))
                .containsEntry("status", "UNAVAILABLE")
                .containsEntry("version", 1);
    }

    @Test
    void sendsTheReportedIncidentWithoutText() throws Exception {
        controlRoom.subscribeAndWait(INCIDENTS_TOPIC, messagingTemplate);
        String operatorSubject = jdbcClient
                .sql("SELECT keycloak_sub FROM user_account WHERE username = 'demo-operator'")
                .query(String.class)
                .single();

        Incident incident = reportIncidentUseCase.execute(
                new IncidentReport("WILDFIRE", 1, BELLECOUR, null, null), operatorSubject);

        Map<String, Object> message = JsonPath.read(controlRoom.nextMessage(), "$");
        assertThat(message)
                .containsOnly(
                        Map.entry("type", "INCIDENT_CHANGED"), Map.entry("incidentId", Math.toIntExact(incident.id())));
    }

    private void receive(int sequence, FrameData frameData, Instant receivedAt) {
        receiveFrameUseCase.execute(new FrameEncoder().encode(new Frame(RADIO_ID, sequence, frameData)), receivedAt);
    }
}
