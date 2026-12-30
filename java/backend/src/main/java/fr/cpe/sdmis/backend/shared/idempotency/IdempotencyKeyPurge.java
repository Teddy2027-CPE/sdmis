package fr.cpe.sdmis.backend.shared.idempotency;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class IdempotencyKeyPurge {

    private static final Duration RETENTION = Duration.ofHours(24);

    private final IdempotencyKeyStore idempotencyKeyStore;
    private final Clock clock;

    IdempotencyKeyPurge(IdempotencyKeyStore idempotencyKeyStore, Clock clock) {
        this.idempotencyKeyStore = idempotencyKeyStore;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    void deleteOldKeys() {
        idempotencyKeyStore.deleteCreatedBefore(clock.instant().minus(RETENTION));
    }
}
