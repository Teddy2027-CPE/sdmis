package fr.cpe.sdmis.backend.account.repository;

import java.util.Optional;

public interface AccountRepository {

    Optional<Long> findActiveIdByKeycloakSubject(String keycloakSubject);
}
