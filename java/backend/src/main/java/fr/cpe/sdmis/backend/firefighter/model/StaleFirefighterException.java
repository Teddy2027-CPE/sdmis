package fr.cpe.sdmis.backend.firefighter.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class StaleFirefighterException extends BusinessException {

    public StaleFirefighterException() {
        super(ProblemCode.STALE_VERSION);
    }
}
