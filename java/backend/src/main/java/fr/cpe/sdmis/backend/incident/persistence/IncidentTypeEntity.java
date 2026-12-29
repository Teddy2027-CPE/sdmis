package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.IncidentType;
import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "incident_type")
class IncidentTypeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> label;

    private String icon;

    private boolean systemManaged;

    private boolean active;

    protected IncidentTypeEntity() {}

    IncidentType toModel() {
        return new IncidentType(id, code, new LocalizedText(label), icon);
    }
}
