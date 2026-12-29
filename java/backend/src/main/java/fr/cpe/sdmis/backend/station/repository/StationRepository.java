package fr.cpe.sdmis.backend.station.repository;

import fr.cpe.sdmis.backend.station.model.Station;
import java.util.List;

public interface StationRepository {

    List<Station> findAllActive();
}
