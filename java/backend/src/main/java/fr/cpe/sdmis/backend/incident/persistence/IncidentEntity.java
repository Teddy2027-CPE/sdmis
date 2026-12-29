package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.Incident;
import fr.cpe.sdmis.backend.incident.model.NewIncident;
import fr.cpe.sdmis.common.frame.Coordinates;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

@Entity
@Table(name = "incident")
class IncidentEntity {

    private static final int WGS84 = 4326;
    private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(new PrecisionModel(), WGS84);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_type_id")
    private IncidentTypeEntity type;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int severity;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int processedSeverity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private IncidentStatus status;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    private Point position;

    private String address;

    private String description;

    private Instant occurredAt;

    private long reportedBy;

    private Instant reportedAt;

    @Version
    private int version;

    protected IncidentEntity() {}

    IncidentEntity(NewIncident newIncident, IncidentTypeEntity type) {
        this.type = type;
        this.severity = newIncident.severity();
        this.processedSeverity = newIncident.severity();
        this.status = IncidentStatus.REPORTED;
        this.position = GEOMETRY_FACTORY.createPoint(new Coordinate(
                newIncident.position().lon(), newIncident.position().lat()));
        this.address = newIncident.address();
        this.description = newIncident.description();
        this.occurredAt = newIncident.reportedAt();
        this.reportedBy = newIncident.reportedBy();
        this.reportedAt = newIncident.reportedAt();
    }

    Incident toModel() {
        return new Incident(
                id,
                type.toModel(),
                severity,
                status,
                new Coordinates(position.getY(), position.getX()),
                address,
                description,
                reportedAt,
                version);
    }
}
