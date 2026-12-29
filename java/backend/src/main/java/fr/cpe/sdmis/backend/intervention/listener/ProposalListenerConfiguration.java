package fr.cpe.sdmis.backend.intervention.listener;

import fr.cpe.sdmis.backend.intervention.usecase.AnnounceProposalsUseCase;
import fr.cpe.sdmis.common.notification.ChannelListener;
import fr.cpe.sdmis.common.notification.ProposalReady;
import java.sql.DriverManager;
import java.time.Duration;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ProposalListenerConfiguration {

    private static final Duration CATCH_UP_PERIOD = Duration.ofSeconds(30);
    private static final Duration RECONNECTION_DELAY = Duration.ofSeconds(5);

    @Bean(initMethod = "start", destroyMethod = "close")
    ChannelListener proposalChannelListener(
            JdbcConnectionDetails database, AnnounceProposalsUseCase announceProposalsUseCase) {
        return new ChannelListener(
                ProposalReady.CHANNEL,
                () -> DriverManager.getConnection(
                        database.getJdbcUrl(), database.getUsername(), database.getPassword()),
                announceProposalsUseCase::execute,
                CATCH_UP_PERIOD,
                RECONNECTION_DELAY);
    }
}
