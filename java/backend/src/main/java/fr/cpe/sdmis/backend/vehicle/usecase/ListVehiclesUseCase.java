package fr.cpe.sdmis.backend.vehicle.usecase;

import fr.cpe.sdmis.backend.vehicle.model.Vehicle;
import fr.cpe.sdmis.backend.vehicle.repository.VehicleRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListVehiclesUseCase {

    private final VehicleRepository vehicleRepository;

    ListVehiclesUseCase(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional(readOnly = true)
    public List<Vehicle> execute() {
        return vehicleRepository.findAllInService();
    }
}
