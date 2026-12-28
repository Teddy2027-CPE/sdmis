package fr.cpe.sdmis.backend.incident.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface IncidentTypeEntityRepository extends JpaRepository<IncidentTypeEntity, Long> {

    List<IncidentTypeEntity> findByActiveTrueAndSystemManagedFalseOrderById();
}
