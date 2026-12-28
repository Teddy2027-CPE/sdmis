package fr.cpe.sdmis.backend.vehicle.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface VehicleTypeEntityRepository extends JpaRepository<VehicleTypeEntity, Long> {

    List<VehicleTypeEntity> findByActiveTrueOrderById();
}
