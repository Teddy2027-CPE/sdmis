package fr.cpe.sdmis.backend.radio.model;

import fr.cpe.sdmis.common.frame.Frame;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;

public record ReceivedFrame(Frame frame, byte[] content, Instant gatewayReceivedAt) {

    private static final Duration MAXIMUM_CLOCK_DIFFERENCE = Duration.ofMinutes(1);

    public byte[] fingerprint() {
        try {
            return MessageDigest.getInstance("SHA-256").digest(content);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public boolean isTimestampReliable(Instant frameTimestamp) {
        Duration clockDifference =
                Duration.between(frameTimestamp, gatewayReceivedAt).abs();
        return clockDifference.compareTo(MAXIMUM_CLOCK_DIFFERENCE) <= 0;
    }

    public Instant recordedAt(Instant frameTimestamp) {
        return isTimestampReliable(frameTimestamp) ? frameTimestamp : gatewayReceivedAt;
    }
}
