package fr.cpe.sdmis.backend.shared.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiPathConfiguration implements WebMvcConfigurer {

    public static final String API_PREFIX = "/api/v1";
    private static final String APPLICATION_PACKAGE = "fr.cpe.sdmis.backend";

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_PREFIX, HandlerTypePredicate.forBasePackage(APPLICATION_PACKAGE));
    }
}
