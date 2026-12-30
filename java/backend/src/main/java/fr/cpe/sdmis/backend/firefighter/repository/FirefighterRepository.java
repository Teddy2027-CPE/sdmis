package fr.cpe.sdmis.backend.firefighter.repository;

import fr.cpe.sdmis.backend.firefighter.model.Firefighter;
import fr.cpe.sdmis.common.firefighter.FirefighterStatus;
import java.time.Instant;
import java.util.Optional;

public interface FirefighterRepository {

    Optional<Firefighter> findActiveByKeycloakSubject(String keycloakSubject);

    Optional<Firefighter> findAndLockActiveByKeycloakSubject(String keycloakSubject);

    void changeStatus(long firefighterId, FirefighterStatus status, Instant changedAt);
}
