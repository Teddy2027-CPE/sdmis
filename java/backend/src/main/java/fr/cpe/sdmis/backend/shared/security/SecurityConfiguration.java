package fr.cpe.sdmis.backend.shared.security;

import fr.cpe.sdmis.backend.shared.web.ApiPathConfiguration;
import fr.cpe.sdmis.backend.shared.websocket.WebSocketConfiguration;
import jakarta.servlet.DispatcherType;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
class SecurityConfiguration {

    private static final String[] PUBLIC_PATHS = {
        "/actuator/health/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
    };

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityExceptionForwarder securityExceptionForwarder,
            JwtAuthenticationConverter jwtAuthenticationConverter) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {})
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests.dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(PUBLIC_PATHS)
                        .permitAll()
                        .requestMatchers(WebSocketConfiguration.CONTROL_ROOM_PATH)
                        .permitAll()
                        .requestMatchers(WebSocketConfiguration.GATEWAY_PATH)
                        .hasRole("GATEWAY")
                        .requestMatchers(ApiPathConfiguration.API_PREFIX + "/**")
                        .authenticated()
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(securityExceptionForwarder)
                        .accessDeniedHandler(securityExceptionForwarder))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(securityExceptionForwarder)
                        .accessDeniedHandler(securityExceptionForwarder))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(WebProperties webProperties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(webProperties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key"));
        configuration.setExposedHeaders(List.of("Location"));
        UrlBasedCorsConfigurationSource configurationSource = new UrlBasedCorsConfigurationSource();
        configurationSource.registerCorsConfiguration(ApiPathConfiguration.API_PREFIX + "/**", configuration);
        return configurationSource;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(new KeycloakAuthoritiesConverter());
        return authenticationConverter;
    }
}
