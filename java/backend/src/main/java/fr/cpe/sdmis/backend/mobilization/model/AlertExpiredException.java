package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class AlertExpiredException extends BusinessException {

    public AlertExpiredException() {
        super(ProblemCode.ALERT_EXPIRED);
    }
}
