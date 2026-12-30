package fr.cpe.sdmis.backend.notification.model;

import java.util.Set;

public record DeliveryReport(String failure, Set<String> obsoleteTokens) {

    public static final DeliveryReport NOT_CONFIGURED = new DeliveryReport("NOT_CONFIGURED", Set.of());
}
