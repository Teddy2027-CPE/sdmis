package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository {

    Incident save(NewIncident newIncident);

    Optional<Incident> findById(long incidentId);

    List<Incident> findAllOpen();

    boolean startTreatment(long incidentId, int expectedVersion);

    /** Nouveau statut, vide si l'incident est toujours en cours. */
    Optional<IncidentStatus> endTreatmentIfNothingIsPending(long incidentId);

    boolean close(long incidentId, int expectedVersion, String closingNote, long operatorId, Instant closedAt);

    boolean cancel(long incidentId, int expectedVersion, String reason);
}
