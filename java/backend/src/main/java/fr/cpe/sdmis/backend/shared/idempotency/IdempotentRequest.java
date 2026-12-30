package fr.cpe.sdmis.backend.shared.idempotency;

import java.util.UUID;

record IdempotentRequest(long accountId, UUID key, String methodAndRoute, byte[] fingerprint) {}
