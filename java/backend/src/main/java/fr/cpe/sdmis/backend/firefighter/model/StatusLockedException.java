package fr.cpe.sdmis.backend.firefighter.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class StatusLockedException extends BusinessException {

    public StatusLockedException() {
        super(ProblemCode.STATUS_LOCKED);
    }
}
