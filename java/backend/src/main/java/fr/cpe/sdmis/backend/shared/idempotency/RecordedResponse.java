package fr.cpe.sdmis.backend.shared.idempotency;

record RecordedResponse(byte[] requestFingerprint, int httpStatus, String body) {}
