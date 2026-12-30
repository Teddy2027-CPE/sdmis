package fr.cpe.sdmis.backend.intervention.service;

import fr.cpe.sdmis.backend.incident.model.IncidentChanged;
import fr.cpe.sdmis.backend.incident.model.IncidentEvent;
import fr.cpe.sdmis.backend.incident.model.IncidentEventType;
import fr.cpe.sdmis.backend.incident.repository.IncidentJournal;
import fr.cpe.sdmis.backend.incident.repository.IncidentRepository;
import fr.cpe.sdmis.backend.intervention.model.ActiveAssignment;
import fr.cpe.sdmis.backend.intervention.model.InterventionChanged;
import fr.cpe.sdmis.backend.intervention.model.InterventionStatus;
import fr.cpe.sdmis.backend.intervention.model.VehicleAssignmentStatus;
import fr.cpe.sdmis.backend.intervention.repository.InterventionRepository;
import fr.cpe.sdmis.backend.intervention.repository.VehicleAssignmentRepository;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import fr.cpe.sdmis.common.incident.IncidentStatus;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class InterventionProgressService {

    private static final int WITHOUT_INTERVENTION = 0;

    private final InterventionRepository interventionRepository;
    private final VehicleAssignmentRepository vehicleAssignmentRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentJournal incidentJournal;
    private final ApplicationEventPublisher eventPublisher;

    InterventionProgressService(
            InterventionRepository interventionRepository,
            VehicleAssignmentRepository vehicleAssignmentRepository,
            IncidentRepository incidentRepository,
            IncidentJournal incidentJournal,
            ApplicationEventPublisher eventPublisher) {
        this.interventionRepository = interventionRepository;
        this.vehicleAssignmentRepository = vehicleAssignmentRepository;
        this.incidentRepository = incidentRepository;
        this.incidentJournal = incidentJournal;
        this.eventPublisher = eventPublisher;
    }

    /** Renvoie faux si le statut ne change rien pour ce véhicule. */
    public boolean applyVehicleStatus(long vehicleId, StatusData status, Instant recordedAt) {
        Optional<ActiveAssignment> activeAssignment = vehicleAssignmentRepository.findActiveByVehicleId(vehicleId);
        if (activeAssignment.isEmpty()) {
            return isValidOutsideIntervention(status.statusCode());
        }
        ActiveAssignment assignment = activeAssignment.get();
        if (!concerns(status, assignment)) {
            record(assignment, vehicleId, IncidentEventType.INCONSISTENT_FRAME, recordedAt);
            return false;
        }
        VehicleAssignmentStatus nextStatus = toAssignmentStatus(status.statusCode());
        if (!assignment.status().comesBefore(nextStatus) || isStillAtStation(assignment, status)) {
            return false;
        }

        interventionRepository.lockIfExists(assignment.interventionId());
        vehicleAssignmentRepository.advance(assignment.id(), nextStatus, recordedAt);
        record(assignment, vehicleId, toEventType(status.statusCode()), recordedAt);
        toInterventionStatus(status.statusCode())
                .ifPresent(interventionStatus ->
                        interventionRepository.advance(assignment.interventionId(), interventionStatus));
        if (endIfNobodyWorks(assignment.interventionId(), assignment.incidentId(), recordedAt)) {
            eventPublisher.publishEvent(new IncidentChanged(assignment.incidentId()));
        }
        eventPublisher.publishEvent(new InterventionChanged(assignment.interventionId(), assignment.incidentId()));
        return true;
    }

    /** À appeler après chaque fin, annulation ou panne, sinon l'incident reste ouvert. Vrai si l'incident a changé. */
    public boolean endIfNobodyWorks(long interventionId, long incidentId, Instant endedAt) {
        interventionRepository.completeOrCancelIfNobodyWorks(interventionId, endedAt);
        Optional<IncidentStatus> newIncidentStatus = incidentRepository.endTreatmentIfNothingIsPending(incidentId);
        if (newIncidentStatus.filter(IncidentStatus.RESOLVED::equals).isPresent()) {
            incidentJournal.record(
                    IncidentEvent.ofIncident(incidentId, IncidentEventType.INCIDENT_RESOLVED, endedAt, Map.of()));
        }
        return newIncidentStatus.isPresent();
    }

    private void record(ActiveAssignment assignment, long vehicleId, IncidentEventType type, Instant recordedAt) {
        incidentJournal.record(IncidentEvent.ofIntervention(
                        assignment.incidentId(),
                        assignment.interventionId(),
                        type,
                        recordedAt,
                        Map.of("vehicle", assignment.vehicleName()))
                .about(vehicleId));
    }

    private static boolean concerns(StatusData status, ActiveAssignment assignment) {
        return status.interventionRadioNumber() == assignment.radioNumber()
                || status.interventionRadioNumber() == WITHOUT_INTERVENTION
                        && isValidOutsideIntervention(status.statusCode());
    }

    private static boolean isValidOutsideIntervention(VehicleStatusCode statusCode) {
        return statusCode == VehicleStatusCode.AVAILABLE_AT_STATION || statusCode == VehicleStatusCode.UNAVAILABLE;
    }

    private static boolean isStillAtStation(ActiveAssignment assignment, StatusData status) {
        return assignment.status() == VehicleAssignmentStatus.DISPATCHED
                && status.statusCode() == VehicleStatusCode.AVAILABLE_AT_STATION;
    }

    private static VehicleAssignmentStatus toAssignmentStatus(VehicleStatusCode statusCode) {
        return switch (statusCode) {
            case EN_ROUTE -> VehicleAssignmentStatus.EN_ROUTE;
            case ON_SITE -> VehicleAssignmentStatus.ON_SITE;
            case WORK_COMPLETED -> VehicleAssignmentStatus.RETURNING;
            case AVAILABLE_AT_STATION -> VehicleAssignmentStatus.COMPLETED;
            case UNAVAILABLE -> VehicleAssignmentStatus.INTERRUPTED;
        };
    }

    private static IncidentEventType toEventType(VehicleStatusCode statusCode) {
        return switch (statusCode) {
            case EN_ROUTE -> IncidentEventType.DEPARTED;
            case ON_SITE -> IncidentEventType.ARRIVED;
            case WORK_COMPLETED -> IncidentEventType.WORK_COMPLETED;
            case AVAILABLE_AT_STATION -> IncidentEventType.RETURNED_TO_STATION;
            case UNAVAILABLE -> IncidentEventType.VEHICLE_BROKEN_DOWN;
        };
    }

    private static Optional<InterventionStatus> toInterventionStatus(VehicleStatusCode statusCode) {
        return switch (statusCode) {
            case EN_ROUTE -> Optional.of(InterventionStatus.IN_PROGRESS);
            case ON_SITE, WORK_COMPLETED -> Optional.of(InterventionStatus.ON_SITE);
            case AVAILABLE_AT_STATION, UNAVAILABLE -> Optional.empty();
        };
    }
}
