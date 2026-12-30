package fr.cpe.sdmis.backend.firefighter.repository;

import fr.cpe.sdmis.backend.firefighter.model.Phone;
import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import java.time.Instant;

public interface PhoneRepository {

    Phone register(long accountId, String token, MobilePlatform platform, Instant registeredAt);

    void forget(long accountId, long phoneId);
}
