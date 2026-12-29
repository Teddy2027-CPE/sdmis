package fr.cpe.sdmis.backend.vehicle.persistence;

import fr.cpe.sdmis.backend.vehicle.model.VehicleType;
import fr.cpe.sdmis.backend.vehicle.repository.VehicleTypeRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
class JpaVehicleTypeRepository implements VehicleTypeRepository {

    private final VehicleTypeEntityRepository vehicleTypeEntityRepository;

    JpaVehicleTypeRepository(VehicleTypeEntityRepository vehicleTypeEntityRepository) {
        this.vehicleTypeEntityRepository = vehicleTypeEntityRepository;
    }

    @Override
    public List<VehicleType> findAllActive() {
        return vehicleTypeEntityRepository.findByActiveTrueOrderById().stream()
                .map(VehicleTypeEntity::toModel)
                .toList();
    }
}
