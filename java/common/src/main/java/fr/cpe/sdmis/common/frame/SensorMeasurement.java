package fr.cpe.sdmis.common.frame;

public record SensorMeasurement(int sensorCode, int rawValue) {

    public SensorMeasurement {
        ValueRange.requireBetween(0, ValueRange.UNSIGNED_BYTE_MAXIMUM, sensorCode);
        ValueRange.requireBetween(Short.MIN_VALUE, Short.MAX_VALUE, rawValue);
    }
}
