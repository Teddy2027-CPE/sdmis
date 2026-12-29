package fr.cpe.sdmis.common.frame;

public sealed interface FrameData
        permits PositionData, TelemetryData, StatusData, MissionOrderData, CancellationData, AckData {

    FrameType type();
}
