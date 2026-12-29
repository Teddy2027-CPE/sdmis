package fr.cpe.sdmis.backend.shared.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import fr.cpe.sdmis.backend.DatabaseContainerConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(DatabaseContainerConfiguration.class)
class WebSocketAccessTest {

    private static final String TOPIC = "/topic/test";

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @BeforeEach
    void acceptTokensNamedAfterARole() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String role = invocation.getArgument(0);
            if (role.equals("expired")) {
                throw new BadJwtException("expired");
            }
            return Jwt.withTokenValue(role)
                    .header("alg", "none")
                    .subject("subject")
                    .claim("realm_access", Map.of("roles", List.of(role)))
                    .build();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"operator", "administrator"})
    void theControlRoomReceivesMessages(String keycloakRole) throws Exception {
        ControlRoomClient client = ControlRoomClient.connect(port, keycloakRole);
        client.subscribeAndWait(TOPIC, messagingTemplate);

        messagingTemplate.convertAndSend(TOPIC, List.of(1));

        assertThat(client.nextMessage()).isEqualTo("[1]");
        client.disconnect();
    }

    @ParameterizedTest
    @ValueSource(strings = {"firefighter", "gateway", "simulation", "simulated_operator", "expired"})
    void otherTokensAreRefused(String token) {
        assertThatThrownBy(() -> ControlRoomClient.connect(port, token)).isInstanceOf(Exception.class);
    }

    @Test
    void aTokenIsRequired() {
        assertThatThrownBy(() -> ControlRoomClient.connect(port, null)).isInstanceOf(Exception.class);
    }

    @Test
    void anotherWebsiteIsRefused() {
        assertThatThrownBy(() -> ControlRoomClient.connect(port, "operator", "https://example.org"))
                .isInstanceOf(Exception.class);
    }

    @Test
    void theClientCannotSendMessages() throws Exception {
        ControlRoomClient client = ControlRoomClient.connect(port, "operator");

        client.send(TOPIC);

        assertThat(client.refusal()).isNotNull();
    }

    @Test
    void onlyTopicsAreReadable() throws Exception {
        ControlRoomClient client = ControlRoomClient.connect(port, "operator");

        client.subscribe("/user/queue/private");

        assertThat(client.refusal()).isNotNull();
    }
}
