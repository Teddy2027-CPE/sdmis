package fr.cpe.sdmis.backend.incident.usecase;

import static java.util.stream.Collectors.groupingBy;

import fr.cpe.sdmis.backend.incident.model.ReportableIncidentType;
import fr.cpe.sdmis.backend.incident.model.RequiredVehicles;
import fr.cpe.sdmis.backend.incident.repository.IncidentTypeRepository;
import fr.cpe.sdmis.backend.incident.repository.RequiredVehiclesRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListIncidentTypesUseCase {

    private final IncidentTypeRepository incidentTypeRepository;
    private final RequiredVehiclesRepository requiredVehiclesRepository;

    ListIncidentTypesUseCase(
            IncidentTypeRepository incidentTypeRepository, RequiredVehiclesRepository requiredVehiclesRepository) {
        this.incidentTypeRepository = incidentTypeRepository;
        this.requiredVehiclesRepository = requiredVehiclesRepository;
    }

    @Transactional(readOnly = true)
    public List<ReportableIncidentType> execute() {
        Map<Long, List<RequiredVehicles>> requiredVehiclesByType =
                requiredVehiclesRepository.findAll().stream().collect(groupingBy(RequiredVehicles::incidentTypeId));
        return incidentTypeRepository.findAllReportable().stream()
                .map(type ->
                        new ReportableIncidentType(type, requiredVehiclesByType.getOrDefault(type.id(), List.of())))
                .toList();
    }
}
