package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import fr.cpe.sdmis.backend.incident.repository.IncidentTypeRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class JpaIncidentTypeRepository implements IncidentTypeRepository {

    private final IncidentTypeEntityRepository incidentTypeEntityRepository;

    JpaIncidentTypeRepository(IncidentTypeEntityRepository incidentTypeEntityRepository) {
        this.incidentTypeEntityRepository = incidentTypeEntityRepository;
    }

    @Override
    public List<IncidentType> findAllReportable() {
        return incidentTypeEntityRepository.findByActiveTrueAndSystemManagedFalseOrderById().stream()
                .map(IncidentTypeEntity::toModel)
                .toList();
    }

    @Override
    public Optional<IncidentType> findReportableByCode(String code) {
        return incidentTypeEntityRepository
                .findByCodeAndActiveTrueAndSystemManagedFalse(code)
                .map(IncidentTypeEntity::toModel);
    }
}
