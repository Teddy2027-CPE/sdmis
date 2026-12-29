package fr.cpe.sdmis.decision.proposal.repository;

import fr.cpe.sdmis.decision.proposal.model.AvailableVehicle;
import java.util.List;

public interface VehicleRepository {

    List<AvailableVehicle> findAvailableAround(long incidentId);
}
