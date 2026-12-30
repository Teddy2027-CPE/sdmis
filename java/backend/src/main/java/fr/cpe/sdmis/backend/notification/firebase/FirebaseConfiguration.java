package fr.cpe.sdmis.backend.notification.firebase;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.repository.PhoneNotifier;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class FirebaseConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(FirebaseConfiguration.class);
    private static final int CONNECTION_TIMEOUT_IN_MILLISECONDS = 5_000;

    @Bean
    PhoneNotifier phoneNotifier(FirebaseProperties firebaseProperties) throws IOException {
        if (firebaseProperties.accountBase64().isBlank()) {
            LOGGER.warn("No Firebase account: phones will not be notified");
            return (notification, phoneTokens) -> DeliveryReport.NOT_CONFIGURED;
        }
        byte[] account = Base64.getDecoder().decode(firebaseProperties.accountBase64());
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(GoogleCredentials.fromStream(new ByteArrayInputStream(account)))
                .setConnectTimeout(CONNECTION_TIMEOUT_IN_MILLISECONDS)
                .setReadTimeout(CONNECTION_TIMEOUT_IN_MILLISECONDS)
                .build();
        return new FirebasePhoneNotifier(FirebaseMessaging.getInstance(FirebaseApp.initializeApp(options)));
    }
}
