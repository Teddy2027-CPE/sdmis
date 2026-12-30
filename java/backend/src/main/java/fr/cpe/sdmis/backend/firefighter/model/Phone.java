package fr.cpe.sdmis.backend.firefighter.model;

import fr.cpe.sdmis.common.firefighter.MobilePlatform;
import java.time.Instant;

public record Phone(long id, MobilePlatform platform, Instant updatedAt) {}
