package fr.cpe.sdmis.common.frame;

final class FrameChecksum {

    private static final int POLYNOMIAL = 0x1021;
    private static final int INITIAL_VALUE = 0xFFFF;
    private static final int HIGHEST_BIT = 0x8000;

    private FrameChecksum() {}

    static int compute(byte[] bytes, int length) {
        int checksum = INITIAL_VALUE;
        for (int byteIndex = 0; byteIndex < length; byteIndex++) {
            checksum ^= Byte.toUnsignedInt(bytes[byteIndex]) << 8;
            for (int bitIndex = 0; bitIndex < Byte.SIZE; bitIndex++) {
                boolean isHighestBitSet = (checksum & HIGHEST_BIT) != 0;
                checksum = isHighestBitSet ? (checksum << 1) ^ POLYNOMIAL : checksum << 1;
            }
            checksum &= 0xFFFF;
        }
        return checksum;
    }
}
