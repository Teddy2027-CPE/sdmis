package fr.cpe.sdmis.common.frame;

public record Frame(int radioId, int sequence, FrameData data) {

    private static final int MINIMUM_RADIO_ID = 1;
    private static final int MAXIMUM_RADIO_ID = 65534;

    public Frame {
        ValueRange.requireBetween(MINIMUM_RADIO_ID, MAXIMUM_RADIO_ID, radioId);
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_SHORT_MAXIMUM, sequence);
    }
}
