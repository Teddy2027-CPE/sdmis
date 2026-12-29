package fr.cpe.sdmis.common.frame;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class FrameEncoderTest {

    private static final Instant TIMESTAMP = Instant.parse("2026-12-09T14:30:00Z");
    private static final Coordinates LYON = new Coordinates(45.764, 4.8357);

    private final FrameEncoder encoder = new FrameEncoder();
    private final FrameDecoder decoder = new FrameDecoder();

    @Test
    void checksumMatchesReferenceValue() {
        byte[] referenceBytes = "123456789".getBytes(StandardCharsets.US_ASCII);

        assertThat(FrameChecksum.compute(referenceBytes, referenceBytes.length)).isEqualTo(0x29B1);
    }

    @Test
    void capsSpeedAndRoundsHeadingDown() {
        Frame frame = new Frame(42, 1, new PositionData(TIMESTAMP, LYON, 300, 359));

        PositionData decodedPosition =
                (PositionData) decoder.decode(encoder.encode(frame)).data();

        assertThat(decodedPosition.speedKmh()).isEqualTo(255);
        assertThat(decodedPosition.headingDeg()).isEqualTo(358);
    }

    @Test
    void refusesValuesThatCannotBeTransmitted() {
        List<SensorMeasurement> noMeasurement = List.of();

        assertThatThrownBy(() -> new Frame(65535, 0, new AckData(1))).isInstanceOf(InvalidFrameException.class);
        assertThatThrownBy(() -> new Coordinates(Double.NaN, 4.8357)).isInstanceOf(InvalidFrameException.class);
        assertThatThrownBy(() -> new TelemetryData(TIMESTAMP, noMeasurement)).isInstanceOf(InvalidFrameException.class);
    }
}
