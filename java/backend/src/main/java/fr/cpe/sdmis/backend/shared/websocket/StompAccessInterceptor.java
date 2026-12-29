package fr.cpe.sdmis.backend.shared.websocket;

import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.stereotype.Component;

@Component
class StompAccessInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> CONTROL_ROOM_AUTHORITIES = Set.of("ROLE_OPERATOR", "ROLE_ADMINISTRATOR");

    private final JwtAuthenticationProvider authenticationProvider;

    StompAccessInterceptor(JwtDecoder jwtDecoder, JwtAuthenticationConverter jwtAuthenticationConverter) {
        this.authenticationProvider = new JwtAuthenticationProvider(jwtDecoder);
        this.authenticationProvider.setJwtAuthenticationConverter(jwtAuthenticationConverter);
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (headers == null || headers.getCommand() == null) {
            return message;
        }
        switch (headers.getCommand()) {
            case CONNECT, STOMP -> headers.setUser(authenticate(headers));
            case SUBSCRIBE -> requireReadableTopic(headers);
            case UNSUBSCRIBE, DISCONNECT -> {}
            default -> throw new AccessDeniedException("The control room only listens");
        }
        return message;
    }

    private Authentication authenticate(StompHeaderAccessor headers) {
        String authorization = headers.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new AccessDeniedException("A bearer token is required");
        }
        Authentication authentication = authenticationProvider.authenticate(
                new BearerTokenAuthenticationToken(authorization.substring(BEARER_PREFIX.length())));
        if (authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .noneMatch(CONTROL_ROOM_AUTHORITIES::contains)) {
            throw new AccessDeniedException("This role cannot listen to the control room");
        }
        return authentication;
    }

    private static void requireReadableTopic(StompHeaderAccessor headers) {
        String destination = headers.getDestination();
        if (headers.getUser() == null
                || destination == null
                || !destination.startsWith(WebSocketConfiguration.TOPIC_PREFIX + "/")) {
            throw new AccessDeniedException("Subscription refused");
        }
    }
}
