package fr.cpe.sdmis.backend.intervention.repository;

import fr.cpe.sdmis.backend.intervention.model.AvailableVehicle;
import fr.cpe.sdmis.backend.intervention.model.DispatchableVehicle;
import fr.cpe.sdmis.backend.intervention.model.RecalledVehicle;
import java.util.List;
import java.util.Set;

public interface DispatchableVehicleRepository {

    List<AvailableVehicle> findAvailableAround(long incidentId);

    List<DispatchableVehicle> findAndLock(Set<Long> vehicleIds);

    int markDispatched(long vehicleId);

    List<RecalledVehicle> recall(Set<Long> vehicleIds);
}
