package fr.cpe.sdmis.decision.proposal.persistence;

import fr.cpe.sdmis.decision.proposal.model.AvailableVehicle;
import fr.cpe.sdmis.decision.proposal.repository.VehicleRepository;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcVehicleRepository implements VehicleRepository {

    private final JdbcClient jdbcClient;

    JdbcVehicleRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<AvailableVehicle> findAvailableAround(long incidentId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id, vehicle.station_id, vehicle_type.code AS type_code,
                               vehicle_type.min_crew AS minimum_crew,
                               round(ST_Distance(coalesce(vehicle_radio_state.last_position, station.position),
                                                 incident.position))::integer AS distance_meters,
                               EXISTS (SELECT 1 FROM vehicle_assignment
                                         JOIN intervention ON intervention.id = vehicle_assignment.intervention_id
                                        WHERE vehicle_assignment.vehicle_id = vehicle.id
                                          AND vehicle_assignment.status = 'PROPOSED'
                                          AND intervention.status = 'PROPOSED') AS already_proposed
                          FROM vehicle
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                          JOIN station ON station.id = vehicle.station_id
                          LEFT JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                          JOIN incident ON incident.id = :incidentId
                         WHERE vehicle.active AND vehicle.in_service AND vehicle.status = 'AVAILABLE'
                        """)
                .param("incidentId", incidentId)
                .query(AvailableVehicle.class)
                .list();
    }
}
