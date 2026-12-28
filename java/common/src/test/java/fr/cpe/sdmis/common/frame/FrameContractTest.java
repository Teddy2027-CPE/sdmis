package fr.cpe.sdmis.common.frame;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.nio.file.Path;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class FrameContractTest {

    private static final Path CONTRACT_FRAMES = Path.of("..", "..", "contrat", "frames.json");

    private final FrameEncoder encoder = new FrameEncoder();
    private final FrameDecoder decoder = new FrameDecoder();

    static Stream<ContractFrame> validFrames() {
        return contractFrames().filter(contractFrame -> contractFrame.content().has("expected"));
    }

    static Stream<ContractFrame> invalidFrames() {
        return contractFrames().filter(contractFrame -> contractFrame.content().has("error"));
    }

    @Test
    void contractCoversEveryFrameTypeAndEveryError() {
        assertThat(validFrames()
                        .map(contractFrame ->
                                contractFrame.expectedFrame().data().type()))
                .contains(FrameType.values());
        assertThat(invalidFrames().map(ContractFrame::expectedError)).contains(FrameError.values());
    }

    @ParameterizedTest
    @MethodSource("validFrames")
    void decodesValidFrame(ContractFrame contractFrame) {
        assertThat(decoder.decode(contractFrame.bytes())).isEqualTo(contractFrame.expectedFrame());
    }

    @ParameterizedTest
    @MethodSource("validFrames")
    void encodesValidFrame(ContractFrame contractFrame) {
        assertThat(encoder.encode(contractFrame.expectedFrame())).isEqualTo(contractFrame.bytes());
    }

    @ParameterizedTest
    @MethodSource("invalidFrames")
    void rejectsInvalidFrame(ContractFrame contractFrame) {
        InvalidFrameException exception =
                catchThrowableOfType(InvalidFrameException.class, () -> decoder.decode(contractFrame.bytes()));

        assertThat(exception.error()).isEqualTo(contractFrame.expectedError());
    }

    private static Stream<ContractFrame> contractFrames() {
        return new JsonMapper().readTree(CONTRACT_FRAMES).valueStream().map(ContractFrame::new);
    }

    record ContractFrame(JsonNode content) {

        byte[] bytes() {
            return HexFormat.of().parseHex(content.get("hex").asString());
        }

        FrameError expectedError() {
            return FrameError.valueOf(content.get("error").asString());
        }

        Frame expectedFrame() {
            JsonNode expected = content.get("expected");
            FrameType type = FrameType.valueOf(expected.get("type").asString());
            return new Frame(
                    expected.get("radioId").asInt(),
                    expected.get("sequence").asInt(),
                    expectedData(type, expected.get("data")));
        }

        private static FrameData expectedData(FrameType type, JsonNode data) {
            return switch (type) {
                case POSITION ->
                    new PositionData(
                            timestamp(data),
                            coordinates(data),
                            data.get("speedKmh").asInt(),
                            data.get("headingDeg").asInt());
                case TELEMETRY -> new TelemetryData(timestamp(data), measurements(data));
                case STATUS ->
                    new StatusData(
                            timestamp(data),
                            data.get("interventionRadioNumber").asInt(),
                            VehicleStatusCode.fromCode(data.get("statusCode").asInt()));
                case MISSION_ORDER ->
                    new MissionOrderData(
                            data.get("interventionRadioNumber").asInt(),
                            data.get("incidentTypeCode").asInt(),
                            data.get("severity").asInt(),
                            coordinates(data));
                case CANCELLATION ->
                    new CancellationData(data.get("interventionRadioNumber").asInt());
                case ACK -> new AckData(data.get("acknowledgedSequence").asInt());
            };
        }

        private static Instant timestamp(JsonNode data) {
            return Instant.ofEpochSecond(data.get("timestamp").asLong());
        }

        private static Coordinates coordinates(JsonNode data) {
            return new Coordinates(data.get("lat").asDouble(), data.get("lon").asDouble());
        }

        private static List<SensorMeasurement> measurements(JsonNode data) {
            return data.get("measurements")
                    .valueStream()
                    .map(measurement -> new SensorMeasurement(
                            measurement.get("sensorCode").asInt(),
                            measurement.get("rawValue").asInt()))
                    .toList();
        }

        @Override
        public String toString() {
            return content.get("name").asString();
        }
    }
}
