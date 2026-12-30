package fr.cpe.sdmis.backend.notification.firebase;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.api.client.http.LowLevelHttpRequest;
import com.google.api.client.http.LowLevelHttpResponse;
import com.google.api.client.testing.http.MockHttpTransport;
import com.google.api.client.testing.http.MockLowLevelHttpRequest;
import com.google.api.client.testing.http.MockLowLevelHttpResponse;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.jayway.jsonpath.JsonPath;
import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.NotificationType;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FirebasePhoneNotifierTest {

    private static final String UNREGISTERED_ANSWER = """
            {"error": {"status": "NOT_FOUND", "message": "Requested entity was not found.", "details": [
              {"@type": "type.googleapis.com/google.firebase.fcm.v1.FcmError", "errorCode": "UNREGISTERED"}]}}
            """;

    private final Queue<String> receivedMessages = new ConcurrentLinkedQueue<>();
    private FirebaseApp firebaseApp;
    private FirebasePhoneNotifier phoneNotifier;

    @BeforeEach
    void connectToAFakeFirebase() {
        firebaseApp = FirebaseApp.initializeApp(
                FirebaseOptions.builder()
                        .setProjectId("sdmis-test")
                        .setCredentials(GoogleCredentials.create(
                                new AccessToken("test", Date.from(Instant.now().plusSeconds(3600)))))
                        .setHttpTransport(new FakeFirebase())
                        .build(),
                "test");
        phoneNotifier = new FirebasePhoneNotifier(FirebaseMessaging.getInstance(firebaseApp));
    }

    @AfterEach
    void disconnect() {
        firebaseApp.delete();
    }

    @Test
    void sendsOnlyATypeAndAnIdentifierWithHighPriority() {
        DeliveryReport report =
                phoneNotifier.send(new PushNotification(NotificationType.ALERT, 845), List.of("phone-of-camille"));

        assertThat(report.failure()).isNull();
        String message = receivedMessages.element();
        assertThat(JsonPath.<String>read(message, "$.message.token")).isEqualTo("phone-of-camille");
        assertThat(JsonPath.<Map<String, String>>read(message, "$.message.data"))
                .isEqualTo(Map.of("type", "ALERT", "id", "845"));
        assertThat(JsonPath.<String>read(message, "$.message.android.priority")).isEqualTo("high");
        assertThat(JsonPath.<String>read(message, "$.message.android.ttl")).isEqualTo("120s");
        assertThat(message).doesNotContain("\"notification\"");
    }

    @Test
    void reportsThePhonesThatNoLongerHaveTheApplication() {
        DeliveryReport report = phoneNotifier.send(
                new PushNotification(NotificationType.ALERT, 845), List.of("phone-of-camille", "removed-phone"));

        assertThat(report.failure()).isEqualTo("UNREGISTERED");
        assertThat(report.obsoleteTokens()).containsExactly("removed-phone");
        assertThat(receivedMessages).hasSize(2);
    }

    private final class FakeFirebase extends MockHttpTransport {

        @Override
        public LowLevelHttpRequest buildRequest(String method, String url) {
            return new MockLowLevelHttpRequest(url) {
                @Override
                public LowLevelHttpResponse execute() throws IOException {
                    String message = getContentAsString();
                    receivedMessages.add(message);
                    MockLowLevelHttpResponse response =
                            new MockLowLevelHttpResponse().setContentType("application/json");
                    return message.contains("removed-phone")
                            ? response.setStatusCode(404).setContent(UNREGISTERED_ANSWER)
                            : response.setContent("{\"name\": \"projects/sdmis-test/messages/1\"}");
                }
            };
        }
    }
}
