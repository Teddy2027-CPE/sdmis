package fr.cpe.sdmis.common.frame;

public record CancellationData(int interventionRadioNumber) implements FrameData {

    public CancellationData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_SHORT_MAXIMUM, interventionRadioNumber);
    }

    @Override
    public FrameType type() {
        return FrameType.CANCELLATION;
    }
}
