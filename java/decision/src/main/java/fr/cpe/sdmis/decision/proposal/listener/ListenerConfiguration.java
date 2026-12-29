package fr.cpe.sdmis.decision.proposal.listener;

import fr.cpe.sdmis.common.notification.ChannelListener;
import fr.cpe.sdmis.common.notification.IncidentToProcess;
import java.sql.DriverManager;
import java.time.Duration;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ListenerConfiguration {

    private static final Duration CATCH_UP_PERIOD = Duration.ofSeconds(30);
    private static final Duration RECONNECTION_DELAY = Duration.ofSeconds(5);

    @Bean(initMethod = "start", destroyMethod = "close")
    ChannelListener incidentChannelListener(JdbcConnectionDetails database, IncidentListener incidentListener) {
        return new ChannelListener(
                IncidentToProcess.CHANNEL,
                () -> DriverManager.getConnection(
                        database.getJdbcUrl(), database.getUsername(), database.getPassword()),
                incidentListener::processIncidents,
                CATCH_UP_PERIOD,
                RECONNECTION_DELAY);
    }
}
