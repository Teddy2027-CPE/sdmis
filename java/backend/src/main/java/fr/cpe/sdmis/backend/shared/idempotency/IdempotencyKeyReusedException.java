package fr.cpe.sdmis.backend.shared.idempotency;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

class IdempotencyKeyReusedException extends BusinessException {

    IdempotencyKeyReusedException() {
        super(ProblemCode.IDEMPOTENCY_KEY_REUSED);
    }
}
