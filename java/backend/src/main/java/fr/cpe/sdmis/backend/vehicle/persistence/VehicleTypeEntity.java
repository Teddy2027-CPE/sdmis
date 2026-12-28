package fr.cpe.sdmis.backend.vehicle.persistence;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import fr.cpe.sdmis.backend.vehicle.model.VehicleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "vehicle_type")
class VehicleTypeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> label;

    @Column(name = "min_crew")
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int minimumCrew;

    private boolean active;

    protected VehicleTypeEntity() {}

    VehicleType toModel() {
        return new VehicleType(id, code, new LocalizedText(label), minimumCrew);
    }
}
