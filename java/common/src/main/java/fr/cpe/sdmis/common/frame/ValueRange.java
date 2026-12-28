package fr.cpe.sdmis.common.frame;

final class ValueRange {

    static final long UNSIGNED_BYTE_MAXIMUM = 0xFFL;
    static final long UNSIGNED_SHORT_MAXIMUM = 0xFFFFL;
    static final long UNSIGNED_INTEGER_MAXIMUM = 0xFFFFFFFFL;

    private ValueRange() {}

    static void requireBetween(double minimum, double maximum, double value) {
        boolean isWithinRange = value >= minimum && value <= maximum;
        if (!isWithinRange) {
            throw new InvalidFrameException(FrameError.INVALID_VALUE);
        }
    }
}
