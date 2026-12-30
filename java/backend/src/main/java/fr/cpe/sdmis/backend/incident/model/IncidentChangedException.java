package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class IncidentChangedException extends BusinessException {

    public IncidentChangedException() {
        super(ProblemCode.INCIDENT_CHANGED);
    }
}
