package fr.cpe.sdmis.backend.radio.model;

import static org.assertj.core.api.Assertions.assertThat;

import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.Frame;
import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReceivedFrameTest {

    private static final Instant GATEWAY_RECEIVED_AT = Instant.parse("2026-12-09T14:30:00Z");

    private final ReceivedFrame receivedFrame =
            new ReceivedFrame(new Frame(42, 1, new AckData(0)), new byte[0], GATEWAY_RECEIVED_AT);

    @ParameterizedTest
    @CsvSource({
        "2026-12-09T14:29:00Z, 2026-12-09T14:29:00Z",
        "2026-12-09T14:31:00Z, 2026-12-09T14:31:00Z",
        "2026-12-09T14:28:59Z, 2026-12-09T14:30:00Z",
        "2026-12-09T14:31:01Z, 2026-12-09T14:30:00Z"
    })
    void keepsTheFrameTimestampWithinOneMinuteOfTheGateway(Instant frameTimestamp, Instant expectedRecordedAt) {
        assertThat(receivedFrame.recordedAt(frameTimestamp)).isEqualTo(expectedRecordedAt);
    }
}
