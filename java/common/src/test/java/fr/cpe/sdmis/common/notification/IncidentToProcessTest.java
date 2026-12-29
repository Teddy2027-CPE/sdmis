package fr.cpe.sdmis.common.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class IncidentToProcessTest {

    @Test
    void describesAReportedIncident() {
        assertThat(IncidentToProcess.withoutReinforcement(123).toJson())
                .isEqualTo("{\"v\":1,\"incidentId\":123,\"reinforcementRequestId\":null}");
    }

    @Test
    void describesAReinforcementRequest() {
        assertThat(new IncidentToProcess(123, 45L).toJson())
                .isEqualTo("{\"v\":1,\"incidentId\":123,\"reinforcementRequestId\":45}");
    }
}
