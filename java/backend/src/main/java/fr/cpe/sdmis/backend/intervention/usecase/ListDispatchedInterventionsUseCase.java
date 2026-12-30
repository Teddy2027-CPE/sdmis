package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.intervention.model.DispatchedIntervention;
import fr.cpe.sdmis.backend.intervention.repository.VehicleAssignmentRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListDispatchedInterventionsUseCase {

    private final VehicleAssignmentRepository vehicleAssignmentRepository;

    ListDispatchedInterventionsUseCase(VehicleAssignmentRepository vehicleAssignmentRepository) {
        this.vehicleAssignmentRepository = vehicleAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<DispatchedIntervention> execute() {
        return vehicleAssignmentRepository.findDispatchedOfOpenIncidents();
    }
}
