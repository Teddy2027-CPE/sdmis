package fr.cpe.sdmis.common.frame;

import java.util.Arrays;

public enum FrameType {
    POSITION(0x01),
    TELEMETRY(0x02),
    STATUS(0x03),
    MISSION_ORDER(0x10),
    CANCELLATION(0x11),
    ACK(0x7F);

    private final int code;

    FrameType(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    static FrameType fromCode(int code) {
        return Arrays.stream(values())
                .filter(frameType -> frameType.code == code)
                .findFirst()
                .orElseThrow(() -> new InvalidFrameException(FrameError.UNKNOWN_TYPE));
    }
}
