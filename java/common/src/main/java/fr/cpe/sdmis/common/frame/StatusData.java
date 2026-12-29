package fr.cpe.sdmis.common.frame;

import java.time.Instant;

public record StatusData(Instant timestamp, int interventionRadioNumber, VehicleStatusCode statusCode)
        implements FrameData {

    public StatusData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_INTEGER_MAXIMUM, timestamp.getEpochSecond());
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_SHORT_MAXIMUM, interventionRadioNumber);
    }

    @Override
    public FrameType type() {
        return FrameType.STATUS;
    }
}
