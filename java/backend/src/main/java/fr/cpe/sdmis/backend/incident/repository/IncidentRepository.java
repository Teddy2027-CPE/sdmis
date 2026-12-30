package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository {

    Incident save(NewIncident newIncident);

    Optional<Incident> findById(long incidentId);

    List<Incident> findAllOpen();

    boolean startTreatment(long incidentId, int expectedVersion);

    void endTreatmentIfNothingIsPending(long incidentId);
}
