package fr.cpe.sdmis.backend.intervention.broadcast;

import com.fasterxml.jackson.annotation.JsonProperty;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;

record InterventionChangedMessage(long interventionId, long incidentId) {

    static InterventionChangedMessage from(InterventionChanged event) {
        return new InterventionChangedMessage(event.interventionId(), event.incidentId());
    }

    @JsonProperty
    String type() {
        return "INTERVENTION_CHANGED";
    }
}
