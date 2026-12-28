package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.IncidentEvent;

public interface IncidentJournal {

    void record(IncidentEvent incidentEvent);
}
