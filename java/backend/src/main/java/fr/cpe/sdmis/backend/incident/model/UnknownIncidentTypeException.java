package fr.cpe.sdmis.backend.incident.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class UnknownIncidentTypeException extends BusinessException {

    public UnknownIncidentTypeException(String typeCode) {
        super(ProblemCode.UNKNOWN_INCIDENT_TYPE, typeCode);
    }
}
