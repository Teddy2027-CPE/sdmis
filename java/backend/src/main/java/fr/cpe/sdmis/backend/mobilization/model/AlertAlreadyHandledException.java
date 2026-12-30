package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class AlertAlreadyHandledException extends BusinessException {

    public AlertAlreadyHandledException() {
        super(ProblemCode.ALERT_ALREADY_HANDLED);
    }
}
