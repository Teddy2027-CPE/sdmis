package fr.cpe.sdmis.backend.radio.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class UnknownVehicleException extends BusinessException {

    public UnknownVehicleException(int radioId) {
        super(ProblemCode.UNKNOWN_VEHICLE, Integer.toString(radioId));
    }
}
