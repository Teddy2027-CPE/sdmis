package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.model.RadioVehicle;
import fr.cpe.sdmis.backend.radio.model.ReceivedFrame;
import fr.cpe.sdmis.backend.radio.model.UnknownVehicleException;
import fr.cpe.sdmis.backend.radio.repository.RadioVehicleRepository;
import fr.cpe.sdmis.backend.radio.repository.ReceivedFrameRepository;
import fr.cpe.sdmis.backend.radio.repository.SensorMeasurementRepository;
import fr.cpe.sdmis.common.frame.AckData;
import fr.cpe.sdmis.common.frame.CancellationData;
import fr.cpe.sdmis.common.frame.Frame;
import fr.cpe.sdmis.common.frame.FrameDecoder;
import fr.cpe.sdmis.common.frame.MissionOrderData;
import fr.cpe.sdmis.common.frame.PositionData;
import fr.cpe.sdmis.common.frame.StatusData;
import fr.cpe.sdmis.common.frame.TelemetryData;
import fr.cpe.sdmis.common.vehicle.VehicleStatus;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReceiveFrameUseCase {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReceiveFrameUseCase.class);

    private final RadioVehicleRepository radioVehicleRepository;
    private final ReceivedFrameRepository receivedFrameRepository;
    private final SensorMeasurementRepository sensorMeasurementRepository;
    private final FrameDecoder frameDecoder = new FrameDecoder();

    ReceiveFrameUseCase(
            RadioVehicleRepository radioVehicleRepository,
            ReceivedFrameRepository receivedFrameRepository,
            SensorMeasurementRepository sensorMeasurementRepository) {
        this.radioVehicleRepository = radioVehicleRepository;
        this.receivedFrameRepository = receivedFrameRepository;
        this.sensorMeasurementRepository = sensorMeasurementRepository;
    }

    @Transactional
    public void execute(byte[] content, Instant gatewayReceivedAt) {
        Frame frame = frameDecoder.decode(content);
        RadioVehicle vehicle = radioVehicleRepository
                .findAndLockByRadioId(frame.radioId())
                .orElseThrow(() -> new UnknownVehicleException(frame.radioId()));
        ReceivedFrame receivedFrame = new ReceivedFrame(frame, content, gatewayReceivedAt);

        switch (frame.data()) {
            case PositionData position ->
                radioVehicleRepository.savePosition(vehicle, position, receivedFrame.recordedAt(position.timestamp()));
            case TelemetryData telemetry -> saveMeasurements(vehicle, telemetry, receivedFrame);
            case StatusData status -> applyStatusOnce(vehicle, status, receivedFrame);
            case AckData _, MissionOrderData _, CancellationData _ ->
                LOGGER.info("{} frame ignored for vehicle {}", frame.data().type(), vehicle.radioId());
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
        switch (status.statusCode()) {
            case AVAILABLE_AT_STATION -> radioVehicleRepository.updateStatus(vehicle.id(), VehicleStatus.AVAILABLE);
            case UNAVAILABLE -> radioVehicleRepository.updateStatus(vehicle.id(), VehicleStatus.UNAVAILABLE);
            case EN_ROUTE, ON_SITE, WORK_COMPLETED ->
                LOGGER.warn(
                        "Status {} ignored: vehicle {} has no active assignment",
                        status.statusCode(),
                        vehicle.radioId());
        }
    }
}
