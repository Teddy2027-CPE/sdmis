package fr.cpe.sdmis.backend.notification.usecase;

import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import fr.cpe.sdmis.backend.notification.repository.PhoneNotifier;
import fr.cpe.sdmis.backend.notification.repository.PushNotificationRepository;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

// Sans transaction : l'appel à Firebase ne doit pas garder une connexion à la base.
@Component
public class NotifyFirefighterUseCase {

    private static final DeliveryReport WITHOUT_PHONE = new DeliveryReport(null, Set.of());

    private final PushNotificationRepository pushNotificationRepository;
    private final PhoneNotifier phoneNotifier;
    private final Clock clock;

    NotifyFirefighterUseCase(
            PushNotificationRepository pushNotificationRepository, PhoneNotifier phoneNotifier, Clock clock) {
        this.pushNotificationRepository = pushNotificationRepository;
        this.phoneNotifier = phoneNotifier;
        this.clock = clock;
    }

    public void execute(long firefighterId, PushNotification notification) {
        List<String> phoneTokens = pushNotificationRepository.findPhoneTokens(firefighterId);
        DeliveryReport report = phoneTokens.isEmpty() ? WITHOUT_PHONE : phoneNotifier.send(notification, phoneTokens);
        pushNotificationRepository.save(firefighterId, notification, phoneTokens.size(), report, clock.instant());
    }
}
