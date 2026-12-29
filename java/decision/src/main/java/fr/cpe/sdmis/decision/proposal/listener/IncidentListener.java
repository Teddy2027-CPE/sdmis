package fr.cpe.sdmis.decision.proposal.listener;

import fr.cpe.sdmis.decision.proposal.usecase.ListIncidentsToProcessUseCase;
import fr.cpe.sdmis.decision.proposal.usecase.ProposeVehiclesUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class IncidentListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(IncidentListener.class);

    private final ListIncidentsToProcessUseCase listIncidentsToProcessUseCase;
    private final ProposeVehiclesUseCase proposeVehiclesUseCase;

    IncidentListener(
            ListIncidentsToProcessUseCase listIncidentsToProcessUseCase,
            ProposeVehiclesUseCase proposeVehiclesUseCase) {
        this.listIncidentsToProcessUseCase = listIncidentsToProcessUseCase;
        this.proposeVehiclesUseCase = proposeVehiclesUseCase;
    }

    void processIncidents() {
        listIncidentsToProcessUseCase.execute().forEach(this::processSafely);
    }

    private void processSafely(long incidentId) {
        try {
            proposeVehiclesUseCase.execute(incidentId);
        } catch (RuntimeException exception) {
            LOGGER.error("No proposal for incident {}", incidentId, exception);
        }
    }
}
