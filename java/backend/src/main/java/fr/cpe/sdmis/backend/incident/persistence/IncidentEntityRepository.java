package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface IncidentEntityRepository extends JpaRepository<IncidentEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "type")
    Optional<IncidentEntity> findById(Long id);

    @EntityGraph(attributePaths = "type")
    List<IncidentEntity> findByStatusInOrderByReportedAtDescIdDesc(Collection<IncidentStatus> statuses);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE IncidentEntity incident
               SET incident.status = :newStatus, incident.version = incident.version + 1
             WHERE incident.id = :incidentId
               AND incident.version = :expectedVersion
               AND incident.status IN :expectedStatuses
            """)
    int changeStatus(
            long incidentId,
            int expectedVersion,
            Collection<IncidentStatus> expectedStatuses,
            IncidentStatus newStatus);
}
