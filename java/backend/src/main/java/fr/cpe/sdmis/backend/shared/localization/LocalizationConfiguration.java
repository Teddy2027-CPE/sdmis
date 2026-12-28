package fr.cpe.sdmis.backend.shared.localization;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@Configuration
class LocalizationConfiguration {

    @Bean
    LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setSupportedLocales(SupportedLanguages.ALL);
        localeResolver.setDefaultLocale(SupportedLanguages.DEFAULT);
        return localeResolver;
    }
}
