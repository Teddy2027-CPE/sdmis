package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.intervention.service.InterventionProgressService;
import fr.cpe.sdmis.backend.radio.model.RadioVehicle;
import fr.cpe.sdmis.backend.radio.model.ReceivedFrame;
import fr.cpe.sdmis.backend.radio.model.UnknownVehicleException;
import fr.cpe.sdmis.backend.radio.repository.RadioVehicleRepository;
import fr.cpe.sdmis.backend.radio.repository.ReceivedFrameRepository;
import fr.cpe.sdmis.backend.radio.repository.SensorMeasurementRepository;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import fr.cpe.sdmis.backend.radio.service.VehicleOrderService;
import fr.cpe.sdmis.backend.vehicle.model.VehicleMoved;
import fr.cpe.sdmis.backend.vehicle.model.VehiclePosition;
import fr.cpe.sdmis.backend.vehicle.model.VehicleStatusChanged;
import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.CancellationData;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameDecoder;
import fr.cpe.sdmis.common.frame.MissionOrderData;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.TelemetryData;
import fr.cpe.sdmis.common.frame.VehicleStatusCode;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReceiveFrameUseCase {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiveFrameUseCase.class);

    private final RadioVehicleRepository radioVehicleRepository;
    private final ReceivedFrameRepository receivedFrameRepository;
    private final SensorMeasurementRepository sensorMeasurementRepository;
    private final SentFrameRepository sentFrameRepository;
    private final VehicleOrderService vehicleOrderService;
    private final InterventionProgressService interventionProgressService;
    private final ApplicationEventPublisher eventPublisher;
    private final FrameDecoder frameDecoder = new FrameDecoder();

    ReceiveFrameUseCase(
            RadioVehicleRepository radioVehicleRepository,
            ReceivedFrameRepository receivedFrameRepository,
            SensorMeasurementRepository sensorMeasurementRepository,
            SentFrameRepository sentFrameRepository,
            VehicleOrderService vehicleOrderService,
            InterventionProgressService interventionProgressService,
            ApplicationEventPublisher eventPublisher) {
        this.radioVehicleRepository = radioVehicleRepository;
        this.receivedFrameRepository = receivedFrameRepository;
        this.sensorMeasurementRepository = sensorMeasurementRepository;
        this.sentFrameRepository = sentFrameRepository;
        this.vehicleOrderService = vehicleOrderService;
        this.interventionProgressService = interventionProgressService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void execute(byte[] content, Instant gatewayReceivedAt) {
        Frame frame = frameDecoder.decode(content);
        RadioVehicle vehicle = radioVehicleRepository
                .findAndLockByRadioId(frame.radioId())
                .orElseThrow(() -> new UnknownVehicleException(frame.radioId()));
        ReceivedFrame receivedFrame = new ReceivedFrame(frame, content, gatewayReceivedAt);

        switch (frame.data()) {
            case PositionData position -> savePosition(vehicle, position, receivedFrame);
            case TelemetryData telemetry -> saveMeasurements(vehicle, telemetry, receivedFrame);
            case StatusData status -> {
                applyStatusOnce(vehicle, status, receivedFrame);
                vehicleOrderService.acknowledgeFrameOf(vehicle, frame.sequence());
            }
            case AckData acknowledgement ->
                sentFrameRepository
                        .findBySequence(vehicle.id(), acknowledgement.acknowledgedSequence())
                        .ifPresent(vehicleOrderService::receiveAcknowledgement);
            case MissionOrderData _, CancellationData _ ->
                LOGGER.info("{} frame ignored for vehicle {}", frame.data().type(), vehicle.radioId());
        }
    }

    private void savePosition(RadioVehicle vehicle, PositionData position, ReceivedFrame receivedFrame) {
        Instant recordedAt = receivedFrame.recordedAt(position.timestamp());
        if (radioVehicleRepository.savePositionAndCheckIsLatest(vehicle, position, recordedAt)) {
            eventPublisher.publishEvent(new VehicleMoved(
                    vehicle.id(),
                    new VehiclePosition(
                            position.coordinates(), position.speedKmh(), position.headingDeg(), recordedAt)));
        }
    }

    private void saveMeasurements(RadioVehicle vehicle, TelemetryData telemetry, ReceivedFrame receivedFrame) {
        Instant recordedAt = receivedFrame.recordedAt(telemetry.timestamp());
        telemetry
                .measurements()
                .forEach(measurement -> sensorMeasurementRepository.save(vehicle.id(), measurement, recordedAt));
    }

    private void applyStatusOnce(RadioVehicle vehicle, StatusData status, ReceivedFrame receivedFrame) {
        if (!receivedFrameRepository.saveIfNew(vehicle.id(), receivedFrame)) {
            LOGGER.debug("Duplicate status frame ignored for vehicle {}", vehicle.radioId());
            return;
        }
        if (!receivedFrame.isTimestampReliable(status.timestamp())) {
            LOGGER.warn("Status timestamp {} corrected for vehicle {}", status.timestamp(), vehicle.radioId());
        }
        Instant recordedAt = receivedFrame.recordedAt(status.timestamp());
        if (!radioVehicleRepository.saveLastStatusTimeUnlessOlder(vehicle.id(), recordedAt)) {
            LOGGER.info("Late status {} ignored for vehicle {}", status.statusCode(), vehicle.radioId());
            return;
        }
        if (status.statusCode() == VehicleStatusCode.AVAILABLE_AT_STATION
                && vehicle.status() == VehicleStatus.DISPATCHED) {
            LOGGER.info("Vehicle {} is still at its station, waiting for its departure", vehicle.radioId());
            return;
        }
        if (!interventionProgressService.applyVehicleStatus(vehicle.id(), status, recordedAt)) {
            LOGGER.warn("Status {} changes nothing for vehicle {}", status.statusCode(), vehicle.radioId());
            return;
        }
        changeStatus(vehicle, toVehicleStatus(status.statusCode()));
    }

    private static VehicleStatus toVehicleStatus(VehicleStatusCode statusCode) {
        return switch (statusCode) {
            case EN_ROUTE -> VehicleStatus.EN_ROUTE;
            case ON_SITE -> VehicleStatus.ON_SITE;
            case WORK_COMPLETED -> VehicleStatus.RETURNING;
            case AVAILABLE_AT_STATION -> VehicleStatus.AVAILABLE;
            case UNAVAILABLE -> VehicleStatus.UNAVAILABLE;
        };
    }

    private void changeStatus(RadioVehicle vehicle, VehicleStatus status) {
        radioVehicleRepository
                .updateStatusAndGetNewVersion(vehicle.id(), status)
                .map(version -> new VehicleStatusChanged(vehicle.id(), status, version))
                .ifPresent(eventPublisher::publishEvent);
    }
}
