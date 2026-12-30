package fr.cpe.sdmis.backend.intervention.model;

public record DispatchableVehicle(long id, int radioId, String typeCode, boolean available) {

    public String name() {
        return typeCode + " " + radioId;
    }
}
