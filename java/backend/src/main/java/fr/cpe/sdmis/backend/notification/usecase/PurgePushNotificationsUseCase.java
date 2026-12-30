package fr.cpe.sdmis.backend.notification.usecase;

import fr.cpe.sdmis.backend.notification.repository.PushNotificationRepository;
import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PurgePushNotificationsUseCase {

    private static final Duration RETENTION = Duration.ofDays(30);

    private final PushNotificationRepository pushNotificationRepository;
    private final Clock clock;

    PurgePushNotificationsUseCase(PushNotificationRepository pushNotificationRepository, Clock clock) {
        this.pushNotificationRepository = pushNotificationRepository;
        this.clock = clock;
    }

    @Transactional
    public void execute() {
        pushNotificationRepository.deleteSentBefore(clock.instant().minus(RETENTION));
    }
}
