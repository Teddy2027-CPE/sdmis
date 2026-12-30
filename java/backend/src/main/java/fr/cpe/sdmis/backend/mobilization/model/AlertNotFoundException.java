package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class AlertNotFoundException extends BusinessException {

    public AlertNotFoundException() {
        super(ProblemCode.RESOURCE_NOT_FOUND);
    }
}
