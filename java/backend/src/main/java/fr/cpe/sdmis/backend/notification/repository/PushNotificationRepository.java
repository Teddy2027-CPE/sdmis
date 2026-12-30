package fr.cpe.sdmis.backend.notification.repository;

import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import java.time.Instant;
import java.util.List;

public interface PushNotificationRepository {

    List<String> findPhoneTokens(long accountId);

    void save(long accountId, PushNotification notification, int phoneCount, DeliveryReport report, Instant sentAt);

    void deleteSentBefore(Instant limit);
}
