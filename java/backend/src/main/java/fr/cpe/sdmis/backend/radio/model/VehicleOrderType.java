package fr.cpe.sdmis.backend.radio.model;

import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.common.frame.FrameType;
import java.util.Arrays;

public enum VehicleOrderType {
    MISSION_ORDER(
            FrameType.MISSION_ORDER,
            IncidentEventType.MISSION_ORDER_ACKNOWLEDGED,
            IncidentEventType.MISSION_ORDER_FAILED),
    CANCELLATION(
            FrameType.CANCELLATION, IncidentEventType.CANCELLATION_ACKNOWLEDGED, IncidentEventType.CANCELLATION_FAILED);

    private final FrameType frameType;
    private final IncidentEventType acknowledgedEventType;
    private final IncidentEventType failedEventType;

    VehicleOrderType(FrameType frameType, IncidentEventType acknowledgedEventType, IncidentEventType failedEventType) {
        this.frameType = frameType;
        this.acknowledgedEventType = acknowledgedEventType;
        this.failedEventType = failedEventType;
    }

    public static VehicleOrderType fromFrameCode(int frameCode) {
        return Arrays.stream(values())
                .filter(type -> type.frameType.code() == frameCode)
                .findFirst()
                .orElseThrow();
    }

    public IncidentEventType acknowledgedEventType() {
        return acknowledgedEventType;
    }

    public IncidentEventType failedEventType() {
        return failedEventType;
    }
}
