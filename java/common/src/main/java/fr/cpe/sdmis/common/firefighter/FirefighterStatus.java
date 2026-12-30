package fr.cpe.sdmis.common.firefighter;

public enum FirefighterStatus {
    UNAVAILABLE,
    AVAILABLE,
    ALERTED,
    MOBILIZED;

    public boolean isEditable() {
        return this == UNAVAILABLE || this == AVAILABLE;
    }
}
