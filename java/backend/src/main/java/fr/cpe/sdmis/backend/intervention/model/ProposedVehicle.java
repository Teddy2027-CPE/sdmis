package fr.cpe.sdmis.backend.intervention.model;

public record ProposedVehicle(long vehicleId, int radioId, String typeCode, long stationId, Integer distanceMeters) {

    public String name() {
        return typeCode + " " + radioId;
    }
}
