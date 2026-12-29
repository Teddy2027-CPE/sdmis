package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.model.RequiredVehicles;
import fr.cpe.sdmis.backend.incident.repository.RequiredVehiclesRepository;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcRequiredVehiclesRepository implements RequiredVehiclesRepository {

    private final JdbcClient jdbcClient;

    JdbcRequiredVehiclesRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<RequiredVehicles> findAll() {
        return jdbcClient.sql("""
                        SELECT required_resource.incident_type_id, required_resource.severity,
                               vehicle_type.code AS vehicle_type_code, required_resource.quantity
                          FROM required_resource
                          JOIN vehicle_type ON vehicle_type.id = required_resource.vehicle_type_id
                         ORDER BY required_resource.incident_type_id, required_resource.severity, vehicle_type.id
                        """).query(RequiredVehicles.class).list();
    }
}
