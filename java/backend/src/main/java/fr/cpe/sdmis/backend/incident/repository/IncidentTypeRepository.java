package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import java.util.List;
import java.util.Optional;

public interface IncidentTypeRepository {

    List<IncidentType> findAllReportable();

    Optional<IncidentType> findReportableByCode(String code);
}
