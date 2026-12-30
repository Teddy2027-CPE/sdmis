package fr.cpe.sdmis.backend.intervention.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class InterventionChangedException extends BusinessException {

    public InterventionChangedException() {
        super(ProblemCode.INTERVENTION_CHANGED);
    }
}
