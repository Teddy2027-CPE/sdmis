package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface IncidentEntityRepository extends JpaRepository<IncidentEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "type")
    Optional<IncidentEntity> findById(Long id);

    @EntityGraph(attributePaths = "type")
    List<IncidentEntity> findByStatusInOrderByReportedAtDescIdDesc(Collection<IncidentStatus> statuses);
}
