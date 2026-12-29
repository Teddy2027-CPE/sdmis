package fr.cpe.sdmis.common.frame;

import java.time.Instant;

public record PositionData(Instant timestamp, Coordinates coordinates, int speedKmh, int headingDeg)
        implements FrameData {

    public PositionData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_INTEGER_MAXIMUM, timestamp.getEpochSecond());
        ValueRange.requireBetween(0, Integer.MAX_VALUE, speedKmh);
        ValueRange.requireBetween(0, 359, headingDeg);
    }

    @Override
    public FrameType type() {
        return FrameType.POSITION;
    }
}
