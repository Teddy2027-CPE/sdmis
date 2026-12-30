package fr.cpe.sdmis.backend.radio.model;

import fr.cpe.sdmis.common.frame.CancellationData;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.frame.MissionOrderData;

public record OrderRecipient(
        long vehicleId,
        int radioId,
        long interventionId,
        int interventionRadioNumber,
        int incidentTypeCode,
        int severity,
        double lat,
        double lon) {

    public MissionOrderData missionOrder() {
        return new MissionOrderData(interventionRadioNumber, incidentTypeCode, severity, new Coordinates(lat, lon));
    }

    public CancellationData cancellation() {
        return new CancellationData(interventionRadioNumber);
    }
}
