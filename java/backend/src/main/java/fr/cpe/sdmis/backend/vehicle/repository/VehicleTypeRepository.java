package fr.cpe.sdmis.backend.vehicle.repository;

import fr.cpe.sdmis.backend.vehicle.model.VehicleType;
import java.util.List;

public interface VehicleTypeRepository {

    List<VehicleType> findAllActive();
}
