package fr.cpe.sdmis.backend.intervention.usecase;

import fr.cpe.sdmis.backend.incident.model.IncidentNotFoundException;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.AvailableVehicle;
import fr.cpe.sdmis.backend.intervention.repository.DispatchableVehicleRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListAvailableVehiclesUseCase {

    private final IncidentRepository incidentRepository;
    private final DispatchableVehicleRepository dispatchableVehicleRepository;

    ListAvailableVehiclesUseCase(
            IncidentRepository incidentRepository, DispatchableVehicleRepository dispatchableVehicleRepository) {
        this.incidentRepository = incidentRepository;
        this.dispatchableVehicleRepository = dispatchableVehicleRepository;
    }

    @Transactional(readOnly = true)
    public List<AvailableVehicle> execute(long incidentId) {
        incidentRepository.findById(incidentId).orElseThrow(IncidentNotFoundException::new);
        return dispatchableVehicleRepository.findAvailableAround(incidentId);
    }
}
