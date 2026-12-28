package fr.cpe.sdmis.backend.account.persistence;

import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcAccountRepository implements AccountRepository {

    private final JdbcClient jdbcClient;

    JdbcAccountRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Optional<Long> findActiveIdByKeycloakSubject(String keycloakSubject) {
        return jdbcClient
                .sql("SELECT id FROM user_account WHERE keycloak_sub = :keycloakSubject AND active")
                .param("keycloakSubject", keycloakSubject)
                .query(Long.class)
                .optional();
    }
}
