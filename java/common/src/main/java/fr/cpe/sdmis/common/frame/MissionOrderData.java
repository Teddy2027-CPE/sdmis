package fr.cpe.sdmis.common.frame;

public record MissionOrderData(int interventionRadioNumber, int incidentTypeCode, int severity, Coordinates coordinates)
        implements FrameData {

    public MissionOrderData {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_SHORT_MAXIMUM, interventionRadioNumber);
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_BYTE_MAXIMUM, incidentTypeCode);
        ValueRange.requireBetween(1, 3, severity);
    }

    @Override
    public FrameType type() {
        return FrameType.MISSION_ORDER;
    }
}
