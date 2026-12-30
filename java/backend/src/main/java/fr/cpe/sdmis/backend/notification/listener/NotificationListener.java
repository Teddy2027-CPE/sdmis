package fr.cpe.sdmis.backend.notification.listener;

import fr.cpe.sdmis.backend.mobilization.model.AlertSent;
import fr.cpe.sdmis.backend.notification.model.NotificationType;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import fr.cpe.sdmis.backend.notification.usecase.NotifyFirefighterUseCase;
import fr.cpe.sdmis.backend.notification.usecase.PurgePushNotificationsUseCase;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@EnableAsync
class NotificationListener {

    private final NotifyFirefighterUseCase notifyFirefighterUseCase;
    private final PurgePushNotificationsUseCase purgePushNotificationsUseCase;

    NotificationListener(
            NotifyFirefighterUseCase notifyFirefighterUseCase,
            PurgePushNotificationsUseCase purgePushNotificationsUseCase) {
        this.notifyFirefighterUseCase = notifyFirefighterUseCase;
        this.purgePushNotificationsUseCase = purgePushNotificationsUseCase;
    }

    @Async
    @TransactionalEventListener
    void notifyFirefighter(AlertSent event) {
        notifyFirefighterUseCase.execute(
                event.firefighterId(), new PushNotification(NotificationType.ALERT, event.alertId()));
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.DAYS)
    void purgePushNotifications() {
        purgePushNotificationsUseCase.execute();
    }
}
