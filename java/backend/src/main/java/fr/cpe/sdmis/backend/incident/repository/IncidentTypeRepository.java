package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import java.util.List;

public interface IncidentTypeRepository {

    List<IncidentType> findAllReportable();
}
