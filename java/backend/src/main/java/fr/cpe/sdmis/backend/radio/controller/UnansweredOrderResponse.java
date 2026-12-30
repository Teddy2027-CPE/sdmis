package fr.cpe.sdmis.backend.radio.controller;

import fr.cpe.sdmis.backend.radio.model.UnansweredOrder;
import jakarta.validation.constraints.NotNull;

record UnansweredOrderResponse(
        @NotNull Long vehicleId,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Long incidentId,
        @NotNull String orderType) {

    static UnansweredOrderResponse from(UnansweredOrder order) {
        return new UnansweredOrderResponse(
                order.vehicleId(),
                order.radioId(),
                order.typeCode(),
                order.incidentId(),
                order.orderType().name());
    }
}
