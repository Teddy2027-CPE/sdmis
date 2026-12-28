package fr.cpe.sdmis.common.frame;

import java.time.Instant;
import java.util.List;

public record TelemetryData(Instant timestamp, List<SensorMeasurement> measurements) implements FrameData {

    static final int MAXIMUM_MEASUREMENT_COUNT = 6;

    public TelemetryData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_INTEGER_MAXIMUM, timestamp.getEpochSecond());
        ValueRange.requireBetween(1, MAXIMUM_MEASUREMENT_COUNT, measurements.size());
        measurements = List.copyOf(measurements);
    }

    @Override
    public FrameType type() {
        return FrameType.TELEMETRY;
    }
}
