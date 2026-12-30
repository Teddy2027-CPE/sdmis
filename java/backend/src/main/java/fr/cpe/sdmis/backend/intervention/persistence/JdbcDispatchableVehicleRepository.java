package fr.cpe.sdmis.backend.intervention.persistence;

import fr.cpe.sdmis.backend.intervention.model.AvailableVehicle;
import fr.cpe.sdmis.backend.intervention.model.DispatchableVehicle;
import fr.cpe.sdmis.backend.intervention.model.RecalledVehicle;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcDispatchableVehicleRepository implements DispatchableVehicleRepository {

    private static final String AVAILABLE_CONDITION = """
            vehicle.active AND vehicle.in_service AND vehicle.status = 'AVAILABLE'
            AND NOT EXISTS (SELECT 1 FROM vehicle_assignment
                             WHERE vehicle_assignment.vehicle_id = vehicle.id
                               AND vehicle_assignment.status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE', 'RETURNING'))
            """;

    private final JdbcClient jdbcClient;

    JdbcDispatchableVehicleRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<AvailableVehicle> findAvailableAround(long incidentId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id AS vehicle_id, vehicle.radio_id, vehicle_type.code AS type_code,
                               vehicle.station_id,
                               round(ST_Distance(coalesce(vehicle_radio_state.last_position, station.position),
                                                 incident.position))::integer AS distance_meters,
                               EXISTS (SELECT 1 FROM required_resource
                                        WHERE required_resource.incident_type_id = incident.incident_type_id
                                          AND required_resource.vehicle_type_id = vehicle.vehicle_type_id) AS compatible
                          FROM incident
                         CROSS JOIN vehicle
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                          JOIN station ON station.id = vehicle.station_id
                          LEFT JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                         WHERE incident.id = :incidentId AND %s
                         ORDER BY compatible DESC, distance_meters, vehicle.radio_id
                        """.formatted(AVAILABLE_CONDITION))
                .param("incidentId", incidentId)
                .query(AvailableVehicle.class)
                .list();
    }

    @Override
    public List<DispatchableVehicle> findAndLock(Set<Long> vehicleIds) {
        jdbcClient.sql("""
                        SELECT vehicle_id FROM vehicle_radio_state
                         WHERE vehicle_id IN (:vehicleIds) ORDER BY vehicle_id FOR UPDATE
                        """).param("vehicleIds", vehicleIds).query(Long.class).list();
        lockVehicles(vehicleIds);
        return jdbcClient
                .sql("""
                        SELECT vehicle.id, vehicle.radio_id, vehicle_type.code AS type_code, %s AS available
                          FROM vehicle
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                         WHERE vehicle.id IN (:vehicleIds)
                         ORDER BY vehicle.radio_id
                        """.formatted(AVAILABLE_CONDITION))
                .param("vehicleIds", vehicleIds)
                .query(DispatchableVehicle.class)
                .list();
    }

    // NO KEY : une ligne d'historique liée au véhicule peut s'écrire pendant ce temps, sinon interblocage (UC07).
    private void lockVehicles(Set<Long> vehicleIds) {
        jdbcClient
                .sql("SELECT id FROM vehicle WHERE id IN (:vehicleIds) ORDER BY id FOR NO KEY UPDATE")
                .param("vehicleIds", vehicleIds)
                .query(Long.class)
                .list();
    }

    @Override
    public int markDispatched(long vehicleId) {
        return jdbcClient
                .sql("""
                        UPDATE vehicle SET status = 'DISPATCHED', version = version + 1
                         WHERE id = :vehicleId
                        RETURNING version
                        """)
                .param("vehicleId", vehicleId)
                .query(Integer.class)
                .single();
    }

    @Override
    public List<RecalledVehicle> recall(Set<Long> vehicleIds) {
        return jdbcClient
                .sql("""
                        UPDATE vehicle
                           SET status = CASE status WHEN 'EN_ROUTE' THEN 'RETURNING' ELSE 'AVAILABLE' END,
                               version = version + 1
                         WHERE id IN (:vehicleIds) AND status IN ('DISPATCHED', 'EN_ROUTE')
                        RETURNING id, status, version
                        """)
                .param("vehicleIds", vehicleIds)
                .query(RecalledVehicle.class)
                .list();
    }
}
