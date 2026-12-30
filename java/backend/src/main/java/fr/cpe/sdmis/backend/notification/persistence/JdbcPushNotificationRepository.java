package fr.cpe.sdmis.backend.notification.persistence;

import fr.cpe.sdmis.backend.notification.model.DeliveryReport;
import fr.cpe.sdmis.backend.notification.model.PushNotification;
import fr.cpe.sdmis.backend.notification.repository.PushNotificationRepository;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcPushNotificationRepository implements PushNotificationRepository {

    private final JdbcClient jdbcClient;

    JdbcPushNotificationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<String> findPhoneTokens(long accountId) {
        return jdbcClient
                .sql("SELECT token FROM fcm_token WHERE user_account_id = :accountId ORDER BY id")
                .param("accountId", accountId)
                .query(String.class)
                .list();
    }

    @Override
    public void save(
            long accountId, PushNotification notification, int phoneCount, DeliveryReport report, Instant sentAt) {
        jdbcClient
                .sql("""
                        INSERT INTO push_notification
                          (user_account_id, type, subject_id, sent_at, token_count, result)
                        VALUES (:accountId, :type, :subjectId, :sentAt, :phoneCount, :failure)
                        """)
                .param("accountId", accountId)
                .param("type", notification.type().name())
                .param("subjectId", notification.subjectId())
                .param("sentAt", Timestamp.from(sentAt))
                .param("phoneCount", phoneCount)
                .param("failure", report.failure(), Types.VARCHAR)
                .update();
        if (!report.obsoleteTokens().isEmpty()) {
            jdbcClient
                    .sql("DELETE FROM fcm_token WHERE user_account_id = :accountId AND token IN (:obsoleteTokens)")
                    .param("accountId", accountId)
                    .param("obsoleteTokens", report.obsoleteTokens())
                    .update();
        }
    }

    @Override
    public void deleteSentBefore(Instant limit) {
        jdbcClient
                .sql("DELETE FROM push_notification WHERE sent_at < :limit")
                .param("limit", Timestamp.from(limit))
                .update();
    }
}
