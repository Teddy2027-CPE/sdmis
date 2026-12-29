package fr.cpe.sdmis.backend.incident.broadcast;

import com.fasterxml.jackson.annotation.JsonProperty;
import fr.cpe.sdmis.backend.incident.model.IncidentChanged;

record IncidentChangedMessage(long incidentId) {

    static IncidentChangedMessage from(IncidentChanged event) {
        return new IncidentChangedMessage(event.incidentId());
    }

    @JsonProperty
    String type() {
        return "INCIDENT_CHANGED";
    }
}
