package fr.cpe.sdmis.backend.firefighter.persistence;

import fr.cpe.sdmis.backend.firefighter.model.Phone;
import fr.cpe.sdmis.backend.firefighter.repository.PhoneRepository;
import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcPhoneRepository implements PhoneRepository {

    private final JdbcClient jdbcClient;

    JdbcPhoneRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Phone register(long accountId, String token, MobilePlatform platform, Instant registeredAt) {
        long phoneId = jdbcClient
                .sql("""
                        INSERT INTO fcm_token (user_account_id, token, platform, updated_at)
                        VALUES (:accountId, :token, :platform, :registeredAt)
                        ON CONFLICT (token)
                        DO UPDATE SET user_account_id = EXCLUDED.user_account_id, platform = EXCLUDED.platform
                        RETURNING id
                        """)
                .param("accountId", accountId)
                .param("token", token)
                .param("platform", platform.name())
                .param("registeredAt", Timestamp.from(registeredAt))
                .query(Long.class)
                .single();
        return new Phone(phoneId, platform, registeredAt);
    }

    @Override
    public void forget(long accountId, long phoneId) {
        jdbcClient
                .sql("DELETE FROM fcm_token WHERE id = :phoneId AND user_account_id = :accountId")
                .param("phoneId", phoneId)
                .param("accountId", accountId)
                .update();
    }
}
