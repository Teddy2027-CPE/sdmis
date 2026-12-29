package fr.cpe.sdmis.backend.station.usecase;

import fr.cpe.sdmis.backend.station.model.Station;
import fr.cpe.sdmis.backend.station.repository.StationRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListStationsUseCase {

    private final StationRepository stationRepository;

    ListStationsUseCase(StationRepository stationRepository) {
        this.stationRepository = stationRepository;
    }

    @Transactional(readOnly = true)
    public List<Station> execute() {
        return stationRepository.findAllActive();
    }
}
