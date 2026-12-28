package fr.cpe.sdmis.common.frame;

final class FrameLayout {

    static final int HEADER_SIZE = 6;
    static final int CHECKSUM_SIZE = 2;
    static final int MINIMUM_FRAME_SIZE = HEADER_SIZE + CHECKSUM_SIZE;
    static final int MAXIMUM_FRAME_SIZE = 30;
    static final int LENGTH_OFFSET = 5;

    static final int TIMESTAMP_SIZE = 4;
    static final int MEASUREMENT_SIZE = 3;

    static final double COORDINATE_SCALE = 1e7;
    static final int HEADING_STEP_DEG = 2;
    static final int MAXIMUM_ENCODED_SPEED_KMH = 255;

    private FrameLayout() {}

    static boolean isDataLengthValid(FrameType type, int dataLength) {
        return switch (type) {
            case POSITION -> dataLength == 14;
            case TELEMETRY -> isTelemetryLengthValid(dataLength);
            case STATUS -> dataLength == 7;
            case MISSION_ORDER -> dataLength == 12;
            case CANCELLATION, ACK -> dataLength == 2;
        };
    }

    private static boolean isTelemetryLengthValid(int dataLength) {
        int measurementsLength = dataLength - TIMESTAMP_SIZE;
        int maximumMeasurementsLength = TelemetryData.MAXIMUM_MEASUREMENT_COUNT * MEASUREMENT_SIZE;
        return measurementsLength >= MEASUREMENT_SIZE
                && measurementsLength <= maximumMeasurementsLength
                && measurementsLength % MEASUREMENT_SIZE == 0;
    }
}
