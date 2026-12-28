package fr.cpe.sdmis.backend.shared.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sdmis.web")
record WebProperties(List<String> allowedOrigins) {}
