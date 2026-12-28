package fr.cpe.sdmis.common.frame;

import java.util.Arrays;

public enum VehicleStatusCode {
    EN_ROUTE(1),
    ON_SITE(2),
    WORK_COMPLETED(3),
    AVAILABLE_AT_STATION(4),
    UNAVAILABLE(5);

    private final int code;

    VehicleStatusCode(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    public static VehicleStatusCode fromCode(int code) {
        return Arrays.stream(values())
                .filter(vehicleStatusCode -> vehicleStatusCode.code == code)
                .findFirst()
                .orElseThrow(() -> new InvalidFrameException(FrameError.INVALID_VALUE));
    }
}
