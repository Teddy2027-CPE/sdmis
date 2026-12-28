package fr.cpe.sdmis.common.frame;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Arrays;

public final class FrameEncoder {

    public byte[] encode(Frame frame) {
        byte[] data = encodeData(frame.data());
        int checksumOffset = FrameLayout.HEADER_SIZE + data.length;
        ByteBuffer buffer = ByteBuffer.allocate(checksumOffset + FrameLayout.CHECKSUM_SIZE)
                .put((byte) frame.data().type().code())
                .putShort((short) frame.radioId())
                .putShort((short) frame.sequence())
                .put((byte) data.length)
                .put(data);
        return buffer.putShort((short) FrameChecksum.compute(buffer.array(), checksumOffset))
                .array();
    }

    private byte[] encodeData(FrameData frameData) {
        ByteBuffer buffer = ByteBuffer.allocate(FrameLayout.MAXIMUM_FRAME_SIZE);
        switch (frameData) {
            case PositionData position -> encodePosition(buffer, position);
            case TelemetryData telemetry -> encodeTelemetry(buffer, telemetry);
            case StatusData status -> encodeStatus(buffer, status);
            case MissionOrderData missionOrder -> encodeMissionOrder(buffer, missionOrder);
            case CancellationData cancellation -> buffer.putShort((short) cancellation.interventionRadioNumber());
            case AckData acknowledgement -> buffer.putShort((short) acknowledgement.acknowledgedSequence());
        }
        return Arrays.copyOf(buffer.array(), buffer.position());
    }

    private void encodePosition(ByteBuffer buffer, PositionData position) {
        putTimestamp(buffer, position.timestamp());
        putCoordinates(buffer, position.coordinates());
        buffer.put((byte) Math.min(position.speedKmh(), FrameLayout.MAXIMUM_ENCODED_SPEED_KMH));
        buffer.put((byte) (position.headingDeg() / FrameLayout.HEADING_STEP_DEG));
    }

    private void encodeTelemetry(ByteBuffer buffer, TelemetryData telemetry) {
        putTimestamp(buffer, telemetry.timestamp());
        for (SensorMeasurement measurement : telemetry.measurements()) {
            buffer.put((byte) measurement.sensorCode());
            buffer.putShort((short) measurement.rawValue());
        }
    }

    private void encodeStatus(ByteBuffer buffer, StatusData status) {
        putTimestamp(buffer, status.timestamp());
        buffer.putShort((short) status.interventionRadioNumber());
        buffer.put((byte) status.statusCode().code());
    }

    private void encodeMissionOrder(ByteBuffer buffer, MissionOrderData missionOrder) {
        buffer.putShort((short) missionOrder.interventionRadioNumber());
        buffer.put((byte) missionOrder.incidentTypeCode());
        buffer.put((byte) missionOrder.severity());
        putCoordinates(buffer, missionOrder.coordinates());
    }

    private void putTimestamp(ByteBuffer buffer, Instant timestamp) {
        buffer.putInt((int) timestamp.getEpochSecond());
    }

    private void putCoordinates(ByteBuffer buffer, Coordinates coordinates) {
        buffer.putInt((int) Math.round(coordinates.lat() * FrameLayout.COORDINATE_SCALE));
        buffer.putInt((int) Math.round(coordinates.lon() * FrameLayout.COORDINATE_SCALE));
    }
}
