package fr.cpe.sdmis.backend.incident.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface IncidentEntityRepository extends JpaRepository<IncidentEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "type")
    Optional<IncidentEntity> findById(Long id);
}
