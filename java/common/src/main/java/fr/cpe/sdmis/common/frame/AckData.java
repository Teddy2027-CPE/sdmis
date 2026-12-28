package fr.cpe.sdmis.common.frame;

public record AckData(int acknowledgedSequence) implements FrameData {

    public AckData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_SHORT_MAXIMUM, acknowledgedSequence);
    }

    @Override
    public FrameType type() {
        return FrameType.ACK;
    }
}
