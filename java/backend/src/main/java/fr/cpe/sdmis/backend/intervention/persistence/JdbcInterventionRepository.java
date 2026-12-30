package fr.cpe.sdmis.backend.intervention.persistence;

import fr.cpe.sdmis.backend.intervention.model.ActiveIntervention;
import fr.cpe.sdmis.backend.intervention.model.InterventionStatus;
import fr.cpe.sdmis.backend.intervention.model.MissingVehicles;
import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import fr.cpe.sdmis.backend.intervention.model.ProposedVehicle;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcInterventionRepository implements InterventionRepository {

    private static final String PROPOSED_INTERVENTIONS = """
            SELECT intervention.id, intervention.incident_id,
                   coalesce(intervention.proposed_firefighter_count, 0) AS firefighter_count, intervention.version
              FROM intervention
             WHERE intervention.status = 'PROPOSED'
            """;
    private static final String WITHOUT_ANNOUNCEMENT = """
               AND NOT EXISTS (SELECT 1 FROM incident_event
                                WHERE incident_event.intervention_id = intervention.id
                                  AND incident_event.type = 'PROPOSAL_COMPUTED')
            """;
    private static final String OLDEST_FIRST = " ORDER BY intervention.id";

    private final JdbcClient jdbcClient;

    JdbcInterventionRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<ProposedIntervention> findAllProposed() {
        return findProposed(jdbcClient.sql(PROPOSED_INTERVENTIONS + OLDEST_FIRST));
    }

    @Override
    public List<ProposedIntervention> findProposedWithoutAnnouncement() {
        return findProposed(jdbcClient.sql(PROPOSED_INTERVENTIONS + WITHOUT_ANNOUNCEMENT + OLDEST_FIRST));
    }

    @Override
    public boolean lockIfExists(long interventionId) {
        return jdbcClient
                .sql("SELECT id FROM intervention WHERE id = :interventionId FOR UPDATE")
                .param("interventionId", interventionId)
                .query(Long.class)
                .optional()
                .isPresent();
    }

    @Override
    public Optional<ProposedIntervention> findProposed(long interventionId) {
        return findProposed(jdbcClient
                        .sql(PROPOSED_INTERVENTIONS + " AND intervention.id = :interventionId")
                        .param("interventionId", interventionId))
                .stream()
                .findFirst();
    }

    @Override
    public boolean hasProposal(long incidentId) {
        return jdbcClient
                .sql("""
                        SELECT EXISTS (SELECT 1 FROM intervention
                                        WHERE incident_id = :incidentId AND status = 'PROPOSED')
                        """)
                .param("incidentId", incidentId)
                .query(Boolean.class)
                .single();
    }

    @Override
    public void validate(long interventionId, long operatorId, Instant validatedAt) {
        jdbcClient
                .sql("""
                        UPDATE intervention
                           SET status = 'DISPATCHED', radio_number = nextval('intervention_radio_number_seq'),
                               validated_by = :operatorId, validated_at = :validatedAt, version = version + 1
                         WHERE id = :interventionId AND status = 'PROPOSED'
                        """)
                .param("operatorId", operatorId)
                .param("validatedAt", Timestamp.from(validatedAt))
                .param("interventionId", interventionId)
                .update();
    }

    @Override
    public void reject(long interventionId) {
        jdbcClient.sql("""
                        UPDATE intervention SET status = 'REJECTED', version = version + 1
                         WHERE id = :interventionId AND status = 'PROPOSED'
                        """).param("interventionId", interventionId).update();
        removeProposedVehicles(interventionId);
    }

    private void removeProposedVehicles(long interventionId) {
        jdbcClient.sql("""
                        UPDATE vehicle_assignment SET status = 'REMOVED'
                         WHERE intervention_id = :interventionId AND status = 'PROPOSED'
                        """).param("interventionId", interventionId).update();
    }

    @Override
    public long createManual(long incidentId, long operatorId, Instant validatedAt) {
        return jdbcClient
                .sql("""
                        INSERT INTO intervention
                          (incident_id, status, mode, reason, radio_number, validated_by, validated_at)
                        VALUES (:incidentId, 'DISPATCHED', 'MANUAL', 'INITIAL',
                                nextval('intervention_radio_number_seq'), :operatorId, :validatedAt)
                        RETURNING id
                        """)
                .param("incidentId", incidentId)
                .param("operatorId", operatorId)
                .param("validatedAt", Timestamp.from(validatedAt))
                .query(Long.class)
                .single();
    }

    @Override
    public void assignOnly(long interventionId, Set<Long> vehicleIds) {
        jdbcClient
                .sql("""
                        UPDATE vehicle_assignment SET status = 'REMOVED'
                         WHERE intervention_id = :interventionId AND status = 'PROPOSED'
                           AND vehicle_id NOT IN (:vehicleIds)
                        """)
                .param("interventionId", interventionId)
                .param("vehicleIds", vehicleIds)
                .update();
        jdbcClient
                .sql("""
                        INSERT INTO vehicle_assignment
                          (intervention_id, vehicle_id, station_id, status, radio_number, distance_m,
                           compatibility_override)
                        SELECT intervention.id, vehicle.id, vehicle.station_id, 'DISPATCHED', intervention.radio_number,
                               round(ST_Distance(coalesce(vehicle_radio_state.last_position, station.position),
                                                 incident.position))::integer,
                               NOT EXISTS (SELECT 1 FROM required_resource
                                            WHERE required_resource.incident_type_id = incident.incident_type_id
                                              AND required_resource.vehicle_type_id = vehicle.vehicle_type_id)
                          FROM intervention
                          JOIN incident ON incident.id = intervention.incident_id
                          JOIN vehicle ON vehicle.id IN (:vehicleIds)
                          JOIN station ON station.id = vehicle.station_id
                          LEFT JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                         WHERE intervention.id = :interventionId
                        ON CONFLICT (intervention_id, vehicle_id)
                        DO UPDATE SET status = EXCLUDED.status, radio_number = EXCLUDED.radio_number,
                                      station_id = EXCLUDED.station_id, distance_m = EXCLUDED.distance_m
                        """)
                .param("interventionId", interventionId)
                .param("vehicleIds", vehicleIds)
                .update();
    }

    @Override
    public Set<Long> findActiveVehicleIds(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle_id FROM vehicle_assignment
                         WHERE intervention_id = :interventionId AND status IN ('DISPATCHED', 'EN_ROUTE')
                        """)
                .param("interventionId", interventionId)
                .query(Long.class)
                .set();
    }

    @Override
    public Optional<ActiveIntervention> findActive(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT id, incident_id, status IN ('DISPATCHED', 'IN_PROGRESS') AS cancellable, version
                          FROM intervention
                         WHERE id = :interventionId AND status IN ('DISPATCHED', 'IN_PROGRESS', 'ON_SITE')
                        """)
                .param("interventionId", interventionId)
                .query(ActiveIntervention.class)
                .optional();
    }

    @Override
    public void cancelAssignments(long interventionId) {
        jdbcClient.sql("""
                        UPDATE vehicle_assignment
                           SET status = CASE status WHEN 'EN_ROUTE' THEN 'RETURNING' ELSE 'CANCELLED' END
                         WHERE intervention_id = :interventionId AND status IN ('DISPATCHED', 'EN_ROUTE')
                        """).param("interventionId", interventionId).update();
    }

    @Override
    public void advance(long interventionId, InterventionStatus status) {
        jdbcClient
                .sql("""
                        UPDATE intervention SET status = :status, version = version + 1
                         WHERE id = :interventionId
                           AND (status = 'DISPATCHED' OR status = 'IN_PROGRESS' AND :status = 'ON_SITE')
                        """)
                .param("status", status.name())
                .param("interventionId", interventionId)
                .update();
    }

    @Override
    public Optional<Long> cancelProposalOf(long incidentId, Instant cancelledAt) {
        Optional<Long> proposalId = jdbcClient
                .sql("""
                        UPDATE intervention
                           SET status = 'CANCELLED', cancelled_at = :cancelledAt, version = version + 1
                         WHERE incident_id = :incidentId AND status = 'PROPOSED'
                        RETURNING id
                        """)
                .param("cancelledAt", Timestamp.from(cancelledAt))
                .param("incidentId", incidentId)
                .query(Long.class)
                .optional();
        proposalId.ifPresent(this::removeProposedVehicles);
        return proposalId;
    }

    @Override
    public void completeOrCancelIfNobodyWorks(long interventionId, Instant endedAt) {
        jdbcClient
                .sql("""
                        UPDATE intervention
                           SET status = CASE WHEN outcome.completed THEN 'COMPLETED' ELSE 'CANCELLED' END,
                               completed_at = CASE WHEN outcome.completed THEN :endedAt::timestamptz END,
                               cancelled_at = CASE WHEN outcome.completed THEN NULL ELSE :endedAt::timestamptz END,
                               version = version + 1
                          FROM (SELECT EXISTS (SELECT 1 FROM vehicle_assignment
                                                WHERE intervention_id = :interventionId
                                                  AND work_completed_at IS NOT NULL) AS completed) outcome
                         WHERE id = :interventionId
                           AND status IN ('DISPATCHED', 'IN_PROGRESS', 'ON_SITE')
                           AND NOT EXISTS (SELECT 1 FROM vehicle_assignment
                                            WHERE intervention_id = :interventionId
                                              AND vehicle_assignment.status IN ('DISPATCHED', 'EN_ROUTE', 'ON_SITE'))
                        """)
                .param("endedAt", Timestamp.from(endedAt))
                .param("interventionId", interventionId)
                .update();
    }

    private List<ProposedIntervention> findProposed(JdbcClient.StatementSpec query) {
        return query.query(InterventionRow.class).list().stream()
                .map(row -> new ProposedIntervention(
                        row.id(),
                        row.incidentId(),
                        row.firefighterCount(),
                        findVehicles(row.id()),
                        findMissingVehicles(row.id()),
                        row.version()))
                .toList();
    }

    private List<ProposedVehicle> findVehicles(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle.id AS vehicle_id, vehicle.radio_id, vehicle_type.code AS type_code,
                               vehicle_assignment.station_id, vehicle_assignment.distance_m AS distance_meters
                          FROM vehicle_assignment
                          JOIN vehicle ON vehicle.id = vehicle_assignment.vehicle_id
                          JOIN vehicle_type ON vehicle_type.id = vehicle.vehicle_type_id
                         WHERE vehicle_assignment.intervention_id = :interventionId
                           AND vehicle_assignment.status = 'PROPOSED'
                         ORDER BY vehicle_assignment.proposal_rank, vehicle.radio_id
                        """)
                .param("interventionId", interventionId)
                .query(ProposedVehicle.class)
                .list();
    }

    private List<MissingVehicles> findMissingVehicles(long interventionId) {
        return jdbcClient
                .sql("""
                        SELECT vehicle_type.code AS vehicle_type_code,
                               (intervention.missing_resources ->> vehicle_type.code)::integer AS quantity
                          FROM intervention
                          JOIN vehicle_type ON intervention.missing_resources -> vehicle_type.code IS NOT NULL
                         WHERE intervention.id = :interventionId
                         ORDER BY vehicle_type.id
                        """)
                .param("interventionId", interventionId)
                .query(MissingVehicles.class)
                .list();
    }

    private record InterventionRow(long id, long incidentId, int firefighterCount, int version) {}
}
