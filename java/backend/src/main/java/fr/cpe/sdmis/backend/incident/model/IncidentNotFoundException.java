package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class IncidentNotFoundException extends BusinessException {

    public IncidentNotFoundException() {
        super(ProblemCode.RESOURCE_NOT_FOUND);
    }
}
