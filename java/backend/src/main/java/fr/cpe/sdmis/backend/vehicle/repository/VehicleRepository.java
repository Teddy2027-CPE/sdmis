package fr.cpe.sdmis.backend.vehicle.repository;

import fr.cpe.sdmis.backend.vehicle.model.Vehicle;
import java.util.List;

public interface VehicleRepository {

    List<Vehicle> findAllInService();
}
