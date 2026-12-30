package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "incident_event")
class IncidentEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long incidentId;

    private Long interventionId;

    private Long vehicleId;

    private Long firefighterId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private IncidentEventType type;

    private Long authorId;

    private Instant recordedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> details;

    protected IncidentEventEntity() {}

    IncidentEventEntity(IncidentEvent incidentEvent) {
        this.incidentId = incidentEvent.incidentId();
        this.interventionId = incidentEvent.interventionId();
        this.vehicleId = incidentEvent.vehicleId();
        this.firefighterId = incidentEvent.firefighterId();
        this.type = incidentEvent.type();
        this.authorId = incidentEvent.authorId();
        this.recordedAt = incidentEvent.recordedAt();
        this.details = incidentEvent.details();
    }
}
