package fr.cpe.sdmis.backend.incident.persistence;

import fr.cpe.sdmis.backend.incident.repository.DecisionNotifier;
import fr.cpe.sdmis.common.notification.IncidentToProcess;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class PostgresDecisionNotifier implements DecisionNotifier {

    private final JdbcClient jdbcClient;

    PostgresDecisionNotifier(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void requestProposal(long incidentId) {
        jdbcClient
                .sql("SELECT pg_notify(:channel, :payload)")
                .param("channel", IncidentToProcess.CHANNEL)
                .param(
                        "payload",
                        IncidentToProcess.withoutReinforcement(incidentId).toJson())
                .query()
                .singleRow();
    }
}
