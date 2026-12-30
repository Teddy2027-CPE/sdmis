package fr.cpe.sdmis.backend.notification.firebase;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.SendResponse;
import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import fr.cpe.sdmis.backend.notification.repository.PhoneNotifier;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class FirebasePhoneNotifier implements PhoneNotifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(FirebasePhoneNotifier.class);
    private static final long RESPONSE_TIME_IN_MILLISECONDS = 120_000;

    private final FirebaseMessaging firebaseMessaging;

    FirebasePhoneNotifier(FirebaseMessaging firebaseMessaging) {
        this.firebaseMessaging = firebaseMessaging;
    }

    @Override
    public DeliveryReport send(PushNotification notification, List<String> phoneTokens) {
        MulticastMessage message = MulticastMessage.builder()
                .addAllTokens(phoneTokens)
                .putData("type", notification.type().name())
                .putData("id", Long.toString(notification.subjectId()))
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH)
                        .setTtl(RESPONSE_TIME_IN_MILLISECONDS)
                        .build())
                .build();
        try {
            return describe(
                    phoneTokens, firebaseMessaging.sendEachForMulticast(message).getResponses());
        } catch (FirebaseMessagingException exception) {
            LOGGER.warn("Firebase refused a notification", exception);
            return new DeliveryReport(exception.getErrorCode().name(), Set.of());
        }
    }

    private static DeliveryReport describe(List<String> phoneTokens, List<SendResponse> responses) {
        Set<String> obsoleteTokens = new HashSet<>();
        String failure = null;
        for (int phone = 0; phone < responses.size(); phone++) {
            FirebaseMessagingException exception = responses.get(phone).getException();
            if (exception == null) {
                continue;
            }
            failure = nameOf(exception);
            if (exception.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                obsoleteTokens.add(phoneTokens.get(phone));
            }
        }
        return new DeliveryReport(failure, obsoleteTokens);
    }

    private static String nameOf(FirebaseMessagingException exception) {
        MessagingErrorCode messagingErrorCode = exception.getMessagingErrorCode();
        return messagingErrorCode == null ? exception.getErrorCode().name() : messagingErrorCode.name();
    }
}
