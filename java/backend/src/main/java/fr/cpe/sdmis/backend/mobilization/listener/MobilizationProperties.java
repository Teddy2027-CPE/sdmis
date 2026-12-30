package fr.cpe.sdmis.backend.mobilization.listener;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sdmis.firefighter-mobilization")
record MobilizationProperties(boolean enabled) {}
