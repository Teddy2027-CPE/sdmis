package fr.cpe.sdmis.backend.vehicle.broadcast;

import com.fasterxml.jackson.annotation.JsonProperty;
import fr.cpe.sdmis.backend.shared.web.GeographicPosition;
import fr.cpe.sdmis.backend.vehicle.model.VehicleMoved;
import java.time.Instant;

record VehicleMovedMessage(
        long vehicleId, GeographicPosition coordinates, int speedKmh, int headingDeg, Instant recordedAt) {

    static VehicleMovedMessage from(VehicleMoved event) {
        return new VehicleMovedMessage(
                event.vehicleId(),
                GeographicPosition.from(event.position().coordinates()),
                event.position().speedKmh(),
                event.position().headingDeg(),
                event.position().recordedAt());
    }

    @JsonProperty
    String type() {
        return "VEHICLE_MOVED";
    }
}
