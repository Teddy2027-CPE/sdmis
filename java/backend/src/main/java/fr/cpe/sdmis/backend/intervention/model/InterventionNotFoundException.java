package fr.cpe.sdmis.backend.intervention.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class InterventionNotFoundException extends BusinessException {

    public InterventionNotFoundException() {
        super(ProblemCode.RESOURCE_NOT_FOUND);
    }
}
