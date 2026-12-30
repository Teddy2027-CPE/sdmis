package fr.cpe.sdmis.backend.mobilization;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sdmis.firefighter-mobilization")
public record MobilizationProperties(boolean enabled) {}
