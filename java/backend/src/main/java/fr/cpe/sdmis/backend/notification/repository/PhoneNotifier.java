package fr.cpe.sdmis.backend.notification.repository;

import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import java.util.List;

public interface PhoneNotifier {

    DeliveryReport send(PushNotification notification, List<String> phoneTokens);
}
