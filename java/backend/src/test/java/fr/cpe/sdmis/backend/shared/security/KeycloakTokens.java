package fr.cpe.sdmis.backend.shared.security;

import java.util.List;
import java.util.Map;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

public final class KeycloakTokens {

    private KeycloakTokens() {}

    public static JwtRequestPostProcessor tokenWithRole(String keycloakRole) {
        return tokenWithRole(keycloakRole, "user");
    }

    public static JwtRequestPostProcessor tokenWithRole(String keycloakRole, String subject) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(token -> token.subject(subject).claim("realm_access", Map.of("roles", List.of(keycloakRole))))
                .authorities(new KeycloakAuthoritiesConverter());
    }
}
