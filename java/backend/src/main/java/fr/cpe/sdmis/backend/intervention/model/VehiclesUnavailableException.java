package fr.cpe.sdmis.backend.intervention.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;
import java.util.List;

public class VehiclesUnavailableException extends BusinessException {

    public VehiclesUnavailableException(List<String> vehicleNames) {
        super(ProblemCode.VEHICLES_UNAVAILABLE, String.join(", ", vehicleNames));
    }
}
