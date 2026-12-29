package fr.cpe.sdmis.backend.radio.persistence;

import fr.cpe.sdmis.backend.radio.model.ReceivedFrame;
import fr.cpe.sdmis.backend.radio.repository.ReceivedFrameRepository;
import java.sql.Timestamp;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcReceivedFrameRepository implements ReceivedFrameRepository {

    private final JdbcClient jdbcClient;

    JdbcReceivedFrameRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public boolean saveIfNew(long vehicleId, ReceivedFrame receivedFrame) {
        int insertedRowCount = jdbcClient
                .sql("""
                        INSERT INTO received_frame
                          (vehicle_id, sequence_number, fingerprint, frame_type, gateway_received_at, frame)
                        VALUES
                          (:vehicleId, :sequenceNumber, :fingerprint, :frameType, :gatewayReceivedAt, :content)
                        ON CONFLICT DO NOTHING
                        """)
                .param("vehicleId", vehicleId)
                .param("sequenceNumber", receivedFrame.frame().sequence())
                .param("fingerprint", receivedFrame.fingerprint())
                .param("frameType", receivedFrame.frame().data().type().code())
                .param("gatewayReceivedAt", Timestamp.from(receivedFrame.gatewayReceivedAt()))
                .param("content", receivedFrame.content())
                .update();
        return insertedRowCount == 1;
    }
}
