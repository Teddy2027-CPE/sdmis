package fr.cpe.sdmis.backend.shared.idempotency;

import org.springframework.boot.web.servlet.DelegatingFilterProxyRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class IdempotencyConfiguration {

    // Créé à la première requête : le serveur web démarre avant la connexion à la base.
    @Bean
    DelegatingFilterProxyRegistrationBean idempotencyFilterRegistration() {
        return new DelegatingFilterProxyRegistrationBean("idempotencyFilter");
    }
}
