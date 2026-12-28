package fr.cpe.sdmis.backend.incident.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface IncidentEventEntityRepository extends JpaRepository<IncidentEventEntity, Long> {}
