package fr.cpe.sdmis.decision.proposal.persistence;

import fr.cpe.sdmis.decision.proposal.model.ReportedIncident;
import fr.cpe.sdmis.decision.proposal.model.RequiredVehicles;
import fr.cpe.sdmis.decision.proposal.repository.IncidentRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcIncidentRepository implements IncidentRepository {

    private final JdbcClient jdbcClient;

    JdbcIncidentRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Long> findIdsToProcess() {
        return jdbcClient.sql("""
                        SELECT incident.id
                          FROM incident
                         WHERE incident.status = 'REPORTED'
                           AND NOT EXISTS (SELECT 1 FROM intervention
                                            WHERE intervention.incident_id = incident.id
                                              AND intervention.status = 'PROPOSED')
                         ORDER BY incident.severity DESC, incident.reported_at
                        """).query(Long.class).list();
    }

    @Override
    public Optional<ReportedIncident> findReported(long incidentId) {
        return jdbcClient
                .sql("SELECT severity FROM incident WHERE id = :incidentId AND status = 'REPORTED'")
                .param("incidentId", incidentId)
                .query(Integer.class)
                .optional()
                .map(severity ->
                        new ReportedIncident(incidentId, severity, findRequiredVehicles(incidentId, severity)));
    }

    @Override
    public boolean markAwaitingValidation(ReportedIncident incident) {
        return jdbcClient
                        .sql("""
                        UPDATE incident
                           SET status = 'AWAITING_VALIDATION', processed_severity = severity, version = version + 1
                         WHERE id = :incidentId AND status = 'REPORTED' AND severity = :severity
                        """)
                        .param("incidentId", incident.id())
                        .param("severity", incident.severity())
                        .update()
                == 1;
    }

    private List<RequiredVehicles> findRequiredVehicles(long incidentId, int severity) {
        return jdbcClient
                .sql("""
                        SELECT vehicle_type.code AS vehicle_type_code, required_resource.quantity
                          FROM incident
                          JOIN required_resource ON required_resource.incident_type_id = incident.incident_type_id
                          JOIN vehicle_type ON vehicle_type.id = required_resource.vehicle_type_id
                         WHERE incident.id = :incidentId AND required_resource.severity = :severity
                         ORDER BY vehicle_type.id
                        """)
                .param("incidentId", incidentId)
                .param("severity", severity)
                .query(RequiredVehicles.class)
                .list();
    }
}
