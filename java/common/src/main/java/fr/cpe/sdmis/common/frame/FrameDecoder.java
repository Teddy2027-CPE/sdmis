package fr.cpe.sdmis.common.frame;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class FrameDecoder {

    public Frame decode(byte[] bytes) {
        requireValidSize(bytes);
        requireConsistentLength(bytes);
        requireValidChecksum(bytes);

        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        FrameType type = FrameType.fromCode(readUnsignedByte(buffer));
        int radioId = readUnsignedShort(buffer);
        int sequence = readUnsignedShort(buffer);
        int dataLength = readUnsignedByte(buffer);
        requireLengthOfType(type, dataLength);

        return new Frame(radioId, sequence, decodeData(type, buffer.slice(buffer.position(), dataLength)));
    }

    private void requireValidSize(byte[] bytes) {
        boolean isSizeValid =
                bytes.length >= FrameLayout.MINIMUM_FRAME_SIZE && bytes.length <= FrameLayout.MAXIMUM_FRAME_SIZE;
        if (!isSizeValid) {
            throw new InvalidFrameException(FrameError.INVALID_SIZE);
        }
    }

    private void requireConsistentLength(byte[] bytes) {
        int announcedDataLength = Byte.toUnsignedInt(bytes[FrameLayout.LENGTH_OFFSET]);
        int actualDataLength = bytes.length - FrameLayout.MINIMUM_FRAME_SIZE;
        if (announcedDataLength != actualDataLength) {
            throw new InvalidFrameException(FrameError.INVALID_LENGTH);
        }
    }

    private void requireValidChecksum(byte[] bytes) {
        int checksumOffset = bytes.length - FrameLayout.CHECKSUM_SIZE;
        int receivedChecksum = Short.toUnsignedInt(ByteBuffer.wrap(bytes).getShort(checksumOffset));
        if (receivedChecksum != FrameChecksum.compute(bytes, checksumOffset)) {
            throw new InvalidFrameException(FrameError.INVALID_CRC);
        }
    }

    private void requireLengthOfType(FrameType type, int dataLength) {
        if (!FrameLayout.isDataLengthValid(type, dataLength)) {
            throw new InvalidFrameException(FrameError.INVALID_LENGTH);
        }
    }

    private FrameData decodeData(FrameType type, ByteBuffer buffer) {
        return switch (type) {
            case POSITION -> decodePosition(buffer);
            case TELEMETRY -> decodeTelemetry(buffer);
            case STATUS -> decodeStatus(buffer);
            case MISSION_ORDER -> decodeMissionOrder(buffer);
            case CANCELLATION -> new CancellationData(readUnsignedShort(buffer));
            case ACK -> new AckData(readUnsignedShort(buffer));
        };
    }

    private PositionData decodePosition(ByteBuffer buffer) {
        Instant timestamp = readTimestamp(buffer);
        Coordinates coordinates = readCoordinates(buffer);
        int speedKmh = readUnsignedByte(buffer);
        int headingDeg = readUnsignedByte(buffer) * FrameLayout.HEADING_STEP_DEG;
        return new PositionData(timestamp, coordinates, speedKmh, headingDeg);
    }

    private TelemetryData decodeTelemetry(ByteBuffer buffer) {
        Instant timestamp = readTimestamp(buffer);
        List<SensorMeasurement> measurements = new ArrayList<>();
        while (buffer.hasRemaining()) {
            int sensorCode = readUnsignedByte(buffer);
            int rawValue = buffer.getShort();
            measurements.add(new SensorMeasurement(sensorCode, rawValue));
        }
        return new TelemetryData(timestamp, measurements);
    }

    private StatusData decodeStatus(ByteBuffer buffer) {
        Instant timestamp = readTimestamp(buffer);
        int interventionRadioNumber = readUnsignedShort(buffer);
        VehicleStatusCode statusCode = VehicleStatusCode.fromCode(readUnsignedByte(buffer));
        return new StatusData(timestamp, interventionRadioNumber, statusCode);
    }

    private MissionOrderData decodeMissionOrder(ByteBuffer buffer) {
        int interventionRadioNumber = readUnsignedShort(buffer);
        int incidentTypeCode = readUnsignedByte(buffer);
        int severity = readUnsignedByte(buffer);
        return new MissionOrderData(interventionRadioNumber, incidentTypeCode, severity, readCoordinates(buffer));
    }

    private Instant readTimestamp(ByteBuffer buffer) {
        return Instant.ofEpochSecond(Integer.toUnsignedLong(buffer.getInt()));
    }

    private Coordinates readCoordinates(ByteBuffer buffer) {
        double lat = buffer.getInt() / FrameLayout.COORDINATE_SCALE;
        double lon = buffer.getInt() / FrameLayout.COORDINATE_SCALE;
        return new Coordinates(lat, lon);
    }

    private int readUnsignedByte(ByteBuffer buffer) {
        return Byte.toUnsignedInt(buffer.get());
    }

    private int readUnsignedShort(ByteBuffer buffer) {
        return Short.toUnsignedInt(buffer.getShort());
    }
}
