package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import java.util.Optional;

public interface IncidentRepository {

    Incident save(NewIncident newIncident);

    Optional<Incident> findById(long incidentId);
}
