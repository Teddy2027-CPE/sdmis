package fr.cpe.sdmis.decision.proposal.persistence;

import fr.cpe.sdmis.common.notification.ProposalReady;
import fr.cpe.sdmis.decision.proposal.model.AvailableVehicle;
import fr.cpe.sdmis.decision.proposal.model.Proposal;
import fr.cpe.sdmis.decision.proposal.model.RequiredVehicles;
import fr.cpe.sdmis.decision.proposal.repository.ProposalRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcProposalRepository implements ProposalRepository {

    private static final int MISSING_RESOURCES_VERSION = 1;

    private final JdbcClient jdbcClient;
    private final JsonMapper jsonMapper;

    JdbcProposalRepository(JdbcClient jdbcClient, JsonMapper jsonMapper) {
        this.jdbcClient = jdbcClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void saveAndNotify(long incidentId, Proposal proposal) {
        jdbcClient
                .sql("""
                        INSERT INTO intervention
                          (incident_id, status, mode, reason, proposed_firefighter_count, missing_resources)
                        VALUES (:incidentId, 'PROPOSED', 'AUTO', 'INITIAL', :firefighterCount, :missingResources::jsonb)
                        ON CONFLICT DO NOTHING
                        RETURNING id
                        """)
                .param("incidentId", incidentId)
                .param("firefighterCount", proposal.firefighterCount())
                .param("missingResources", toMissingResources(proposal.missingVehicles()))
                .query(Long.class)
                .optional()
                .ifPresent(interventionId -> {
                    saveVehicles(interventionId, proposal.vehicles());
                    notifyBackend(interventionId);
                });
    }

    private void saveVehicles(long interventionId, List<AvailableVehicle> vehicles) {
        int rank = 1;
        for (AvailableVehicle vehicle : vehicles) {
            jdbcClient
                    .sql("""
                            INSERT INTO vehicle_assignment
                              (intervention_id, vehicle_id, station_id, status, distance_m, proposal_rank)
                            VALUES (:interventionId, :vehicleId, :stationId, 'PROPOSED', :distanceMeters, :rank)
                            """)
                    .param("interventionId", interventionId)
                    .param("vehicleId", vehicle.id())
                    .param("stationId", vehicle.stationId())
                    .param("distanceMeters", vehicle.distanceMeters())
                    .param("rank", rank++)
                    .update();
        }
    }

    private void notifyBackend(long interventionId) {
        jdbcClient
                .sql("SELECT pg_notify(:channel, :payload)")
                .param("channel", ProposalReady.CHANNEL)
                .param("payload", new ProposalReady(interventionId).toJson())
                .query()
                .singleRow();
    }

    private String toMissingResources(List<RequiredVehicles> missingVehicles) {
        if (missingVehicles.isEmpty()) {
            return null;
        }
        Map<String, Integer> missingResources = new LinkedHashMap<>();
        missingResources.put("v", MISSING_RESOURCES_VERSION);
        missingVehicles.forEach(missing -> missingResources.put(missing.vehicleTypeCode(), missing.quantity()));
        return jsonMapper.writeValueAsString(missingResources);
    }
}
