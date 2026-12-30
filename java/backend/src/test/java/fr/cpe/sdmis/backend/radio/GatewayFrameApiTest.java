package fr.cpe.sdmis.backend.radio;

import static fr.cpe.sdmis.backend.shared.security.KeycloakTokens.tokenWithRole;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameData;
import fr.cpe.sdmis.common.frame.FrameEncoder;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.frame.SensorMeasurement;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.TelemetryData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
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
class GatewayFrameApiTest {

    private static final String FRAMES_PATH = "/api/v1/gateway/frames";
    private static final String CONTRACT_FRAME = "AwAqA/kHaxll6ATSAvG6";
    private static final int RADIO_ID = 42;
    private static final Instant NOW = Instant.parse("2026-12-09T14:30:00Z");
    private static final Coordinates BELLECOUR = new Coordinates(45.7578, 4.8320);
    private static final Coordinates PART_DIEU = new Coordinates(45.7600, 4.8560);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void createVehicle() {
        jdbcClient.sql("""
                INSERT INTO station (name, address, position)
                VALUES ('Station', 'Lyon', ST_SetSRID(ST_MakePoint(4.85, 45.76), 4326))
                """).update();
        jdbcClient.sql("""
                INSERT INTO vehicle (radio_id, license_plate, vehicle_type_id, station_id)
                SELECT :radioId, 'TEST-42', vehicle_type.id, station.id
                  FROM vehicle_type CROSS JOIN station
                 WHERE vehicle_type.code = 'FPT' AND station.name = 'Station'
                """).param("radioId", RADIO_ID).update();
        jdbcClient
                .sql("INSERT INTO vehicle_radio_state (vehicle_id) SELECT id FROM vehicle WHERE radio_id = :radioId")
                .param("radioId", RADIO_ID)
                .update();
    }

    @Test
    void acceptsTheFrameOfTheContract() throws Exception {
        submit(CONTRACT_FRAME, NOW).andExpect(status().isNoContent());

        assertThat(count("received_frame")).isOne();
    }

    @Test
    void savesAPosition() throws Exception {
        submit(1, new PositionData(NOW, BELLECOUR, 50, 90), NOW).andExpect(status().isNoContent());

        assertThat(jdbcClient.sql("""
                                SELECT ST_Y(last_position::geometry) AS lat, ST_X(last_position::geometry) AS lon,
                                       last_speed_kmh, last_heading_deg
                                  FROM vehicle_radio_state
                                """).query().singleRow())
                .isEqualTo(Map.of(
                        "lat", BELLECOUR.lat(), "lon", BELLECOUR.lon(), "last_speed_kmh", 50, "last_heading_deg", 90));
        assertThat(jdbcClient
                        .sql("SELECT during_intervention FROM vehicle_position")
                        .query(Boolean.class)
                        .single())
                .isFalse();
    }

    @Test
    void aBufferedPositionDoesNotMoveTheVehicleBack() throws Exception {
        submit(2, new PositionData(NOW, PART_DIEU, 50, 90), NOW);
        submit(1, new PositionData(NOW.minusSeconds(10), BELLECOUR, 50, 90), NOW)
                .andExpect(status().isNoContent());

        assertThat(count("vehicle_position")).isEqualTo(2);
        assertThat(jdbcClient
                        .sql("SELECT ST_X(last_position::geometry) FROM vehicle_radio_state")
                        .query(Double.class)
                        .single())
                .isEqualTo(PART_DIEU.lon());
    }

    @Test
    void aPositionSentTwiceIsSavedOnce() throws Exception {
        PositionData position = new PositionData(NOW, BELLECOUR, 50, 90);

        submit(1, position, NOW);
        submit(1, position, NOW.plusSeconds(2)).andExpect(status().isNoContent());

        assertThat(count("vehicle_position")).isOne();
    }

    @Test
    void aStatusSentTwiceIsAppliedOnce() throws Exception {
        StatusData brokenDown = new StatusData(NOW, 0, VehicleStatusCode.UNAVAILABLE);
        StatusData available = new StatusData(NOW.plusSeconds(1), 0, VehicleStatusCode.AVAILABLE_AT_STATION);

        submit(1, brokenDown, NOW);
        submit(2, available, NOW.plusSeconds(1));
        submit(1, brokenDown, NOW.plusSeconds(2)).andExpect(status().isNoContent());

        assertThat(count("received_frame")).isEqualTo(2);
        assertThat(vehicle()).isEqualTo(Map.of("status", "AVAILABLE", "version", 2));
    }

    @Test
    void aLateStatusDoesNotReplaceANewerOne() throws Exception {
        submit(2, new StatusData(NOW.plusSeconds(3), 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW.plusSeconds(3));
        submit(1, new StatusData(NOW, 0, VehicleStatusCode.UNAVAILABLE), NOW.plusSeconds(4))
                .andExpect(status().isNoContent());

        assertThat(count("received_frame")).isEqualTo(2);
        assertThat(vehicle()).isEqualTo(Map.of("status", "AVAILABLE", "version", 0));
    }

    @Test
    void twoStatusesOfTheSameSecondAreBothApplied() throws Exception {
        submit(1, new StatusData(NOW, 0, VehicleStatusCode.UNAVAILABLE), NOW);
        submit(2, new StatusData(NOW, 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW);

        assertThat(vehicle()).isEqualTo(Map.of("status", "AVAILABLE", "version", 2));
    }

    @Test
    void aStatusDatedInTheFutureDoesNotBlockTheNextOnes() throws Exception {
        submit(1, new StatusData(NOW.plusSeconds(3600), 0, VehicleStatusCode.UNAVAILABLE), NOW);
        submit(2, new StatusData(NOW.plusSeconds(10), 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW.plusSeconds(10));

        assertThat(vehicle()).isEqualTo(Map.of("status", "AVAILABLE", "version", 2));
    }

    @Test
    void aNewStatusMayReuseASequenceNumber() throws Exception {
        submit(1, new StatusData(NOW, 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW);
        submit(1, new StatusData(NOW.plusSeconds(30), 0, VehicleStatusCode.UNAVAILABLE), NOW.plusSeconds(30));

        assertThat(count("received_frame")).isEqualTo(2);
        assertThat(vehicle()).isEqualTo(Map.of("status", "UNAVAILABLE", "version", 1));
    }

    @ParameterizedTest
    @EnumSource(
            mode = Mode.EXCLUDE,
            names = {"AVAILABLE_AT_STATION", "UNAVAILABLE"})
    void aStatusOfInterventionIsIgnoredWithoutAssignment(VehicleStatusCode statusCode) throws Exception {
        submit(1, new StatusData(NOW, 7, statusCode), NOW).andExpect(status().isNoContent());

        assertThat(count("received_frame")).isOne();
        assertThat(vehicle()).isEqualTo(Map.of("status", "AVAILABLE", "version", 0));
    }

    @Test
    void aDispatchedVehicleStaysDispatchedUntilItLeaves() throws Exception {
        jdbcClient.sql("UPDATE vehicle SET status = 'DISPATCHED'").update();

        submit(1, new StatusData(NOW, 0, VehicleStatusCode.AVAILABLE_AT_STATION), NOW)
                .andExpect(status().isNoContent());

        assertThat(vehicle()).isEqualTo(Map.of("status", "DISPATCHED", "version", 0));
    }

    @Test
    void savesAMeasurementWhenItChangesOrEveryMinute() throws Exception {
        submitFuelLevel(1, 80, NOW);
        submitFuelLevel(2, 80, NOW.plusSeconds(10));
        submitFuelLevel(3, 79, NOW.plusSeconds(20));
        submitFuelLevel(4, 80, NOW.plusSeconds(30));
        submitFuelLevel(5, 80, NOW.plusSeconds(90));

        assertThat(jdbcClient
                        .sql("SELECT raw_value FROM sensor_measurement ORDER BY recorded_at")
                        .query(Integer.class)
                        .list())
                .containsExactly(80, 79, 80, 80);
        assertThat(jdbcClient
                        .sql("SELECT recorded_at FROM current_sensor_value")
                        .query((resultSet, rowNumber) ->
                                resultSet.getTimestamp("recorded_at").toInstant())
                        .single())
                .isEqualTo(NOW.plusSeconds(90));
    }

    @Test
    void declaresAnUnknownSensor() throws Exception {
        submit(1, new TelemetryData(NOW, List.of(new SensorMeasurement(200, -5))), NOW)
                .andExpect(status().isNoContent());

        assertThat(jdbcClient
                        .sql("SELECT declared FROM sensor_code WHERE code = 200")
                        .query(Boolean.class)
                        .single())
                .isFalse();
        assertThat(count("current_sensor_value")).isOne();
    }

    @Test
    void ignoresAnAcknowledgement() throws Exception {
        submit(1, new AckData(3), NOW).andExpect(status().isNoContent());

        assertThat(count("received_frame")).isZero();
    }

    @Test
    void refusesACorruptedFrame() throws Exception {
        submit("AwAqA/kHaxll6ATSAvG7", NOW)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Trame invalide"))
                .andExpect(jsonPath("$.detail").value("Contrôle de la trame : INVALID_CRC."))
                .andExpect(jsonPath("$.code").value("INVALID_FRAME"));
    }

    @Test
    void refusesAnUnknownVehicle() throws Exception {
        String frame = encode(new Frame(1042, 1, new AckData(3)));

        submit(frame, NOW)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Aucun véhicule ne porte l'ID radio 1042."))
                .andExpect(jsonPath("$.code").value("UNKNOWN_VEHICLE"));
    }

    @Test
    void translatesTheErrorDetail() throws Exception {
        mockMvc.perform(post(FRAMES_PATH)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(encode(new Frame(1042, 1, new AckData(3))), NOW))
                        .with(tokenWithRole("gateway")))
                .andExpect(jsonPath("$.detail").value("No vehicle has radio ID 1042."));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"frame\": \"AwAqA/kHaxll6ATSAvG6\"}",
                "{\"receivedAt\": \"2026-12-09T14:30:01Z\"}",
                "{\"frame\": \"not base64!\", \"receivedAt\": \"2026-12-09T14:30:01Z\"}",
                "{\"frame\": \"AwAqA/kHaxll6ATSAvG6\", \"receivedAt\": \"yesterday\"}"
            })
    void refusesAnIncompleteRequest(String requestBody) throws Exception {
        mockMvc.perform(post(FRAMES_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(tokenWithRole("gateway")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator", "firefighter", "simulation", "simulated_operator"})
    void isReservedToTheGateway(String keycloakRole) throws Exception {
        mockMvc.perform(post(FRAMES_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(CONTRACT_FRAME, NOW))
                        .with(tokenWithRole(keycloakRole)))
                .andExpect(status().isForbidden());
    }

    @Test
    void refusesARequestWithoutToken() throws Exception {
        mockMvc.perform(post(FRAMES_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(CONTRACT_FRAME, NOW)))
                .andExpect(status().isUnauthorized());
    }

    private void submitFuelLevel(int sequence, int fuelLevel, Instant instant) throws Exception {
        submit(sequence, new TelemetryData(instant, List.of(new SensorMeasurement(2, fuelLevel))), instant)
                .andExpect(status().isNoContent());
    }

    private ResultActions submit(int sequence, FrameData frameData, Instant receivedAt) throws Exception {
        return submit(encode(new Frame(RADIO_ID, sequence, frameData)), receivedAt);
    }

    private ResultActions submit(String encodedFrame, Instant receivedAt) throws Exception {
        return mockMvc.perform(post(FRAMES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(encodedFrame, receivedAt))
                .with(tokenWithRole("gateway")));
    }

    private static String encode(Frame frame) {
        return Base64.getEncoder().encodeToString(new FrameEncoder().encode(frame));
    }

    private static String body(String encodedFrame, Instant receivedAt) {
        return "{\"frame\": \"%s\", \"receivedAt\": \"%s\"}".formatted(encodedFrame, receivedAt);
    }

    private int count(String tableName) {
        return jdbcClient
                .sql("SELECT count(*) FROM " + tableName)
                .query(Integer.class)
                .single();
    }

    private Map<String, Object> vehicle() {
        return jdbcClient.sql("SELECT status, version FROM vehicle").query().singleRow();
    }
}
