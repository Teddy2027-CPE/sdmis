package fr.cpe.sdmis.backend.shared.idempotency;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class IdempotencyKeyStore {

    private final JdbcClient jdbcClient;

    IdempotencyKeyStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    boolean saveIfNew(IdempotentRequest request, Instant createdAt) {
        return jdbcClient
                        .sql("""
                                INSERT INTO idempotency_key
                                  (user_account_id, key, request_fingerprint, method_route, created_at)
                                VALUES (:accountId, :key, :fingerprint, :methodAndRoute, :createdAt)
                                ON CONFLICT DO NOTHING
                                """)
                        .param("accountId", request.accountId())
                        .param("key", request.key())
                        .param("fingerprint", request.fingerprint())
                        .param("methodAndRoute", request.methodAndRoute())
                        .param("createdAt", Timestamp.from(createdAt))
                        .update()
                == 1;
    }

    RecordedResponse findResponse(IdempotentRequest request) {
        return jdbcClient
                .sql("""
                        SELECT request_fingerprint, http_status, response_body::text AS body
                          FROM idempotency_key
                         WHERE user_account_id = :accountId AND key = :key
                        """)
                .param("accountId", request.accountId())
                .param("key", request.key())
                .query(RecordedResponse.class)
                .single();
    }

    void saveResponse(IdempotentRequest request, int httpStatus, String body) {
        jdbcClient
                .sql("""
                        UPDATE idempotency_key SET http_status = :httpStatus, response_body = :body::jsonb
                         WHERE user_account_id = :accountId AND key = :key
                        """)
                .param("httpStatus", httpStatus)
                .param("body", body.isEmpty() ? null : body, Types.VARCHAR)
                .param("accountId", request.accountId())
                .param("key", request.key())
                .update();
    }

    void deleteCreatedBefore(Instant limit) {
        jdbcClient
                .sql("DELETE FROM idempotency_key WHERE created_at < :limit")
                .param("limit", Timestamp.from(limit))
                .update();
    }
}
