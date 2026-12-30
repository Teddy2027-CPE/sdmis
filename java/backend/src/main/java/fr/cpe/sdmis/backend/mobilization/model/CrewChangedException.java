package fr.cpe.sdmis.backend.mobilization.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class CrewChangedException extends BusinessException {

    public CrewChangedException() {
        super(ProblemCode.CREW_CHANGED);
    }
}
