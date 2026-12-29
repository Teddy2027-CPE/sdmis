package fr.cpe.sdmis.backend.vehicle.broadcast;

import com.fasterxml.jackson.annotation.JsonProperty;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;

record VehicleStatusChangedMessage(long vehicleId, VehicleStatus status, int version) {

    static VehicleStatusChangedMessage from(VehicleStatusChanged event) {
        return new VehicleStatusChangedMessage(event.vehicleId(), event.status(), event.version());
    }

    @JsonProperty
    String type() {
        return "VEHICLE_STATUS_CHANGED";
    }
}
