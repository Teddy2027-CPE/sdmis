package fr.cpe.sdmis.backend.notification.firebase;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sdmis.firebase")
record FirebaseProperties(String accountBase64) {}
