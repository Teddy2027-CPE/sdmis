package fr.cpe.sdmis.backend.vehicle.usecase;

import fr.cpe.sdmis.backend.vehicle.model.VehicleType;
import fr.cpe.sdmis.backend.vehicle.repository.VehicleTypeRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListVehicleTypesUseCase {

    private final VehicleTypeRepository vehicleTypeRepository;

    ListVehicleTypesUseCase(VehicleTypeRepository vehicleTypeRepository) {
        this.vehicleTypeRepository = vehicleTypeRepository;
    }

    @Transactional(readOnly = true)
    public List<VehicleType> execute() {
        return vehicleTypeRepository.findAllActive();
    }
}
