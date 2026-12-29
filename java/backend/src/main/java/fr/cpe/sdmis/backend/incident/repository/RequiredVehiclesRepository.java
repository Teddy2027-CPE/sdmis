package fr.cpe.sdmis.backend.incident.repository;

import fr.cpe.sdmis.backend.incident.model.RequiredVehicles;
import java.util.List;

public interface RequiredVehiclesRepository {

    List<RequiredVehicles> findAll();
}
