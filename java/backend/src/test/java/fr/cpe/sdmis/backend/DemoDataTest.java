package fr.cpe.sdmis.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

@IntegrationTest
@ActiveProfiles("demo")
class DemoDataTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void demoVehiclesAreReadyToReceiveFrames() {
        assertThat(jdbcClient.sql("""
                                SELECT vehicle.radio_id
                                  FROM vehicle
                                  JOIN vehicle_radio_state ON vehicle_radio_state.vehicle_id = vehicle.id
                                 WHERE vehicle.simulated
                                 ORDER BY vehicle.radio_id
                                """).query(Integer.class).list())
                .hasSize(14)
                .startsWith(1)
                .endsWith(14);
    }

    @Test
    void demoVehiclesCoverTheMostDemandingIncident() {
        assertThat(jdbcClient.sql("""
                                SELECT vehicle_type.code
                                  FROM required_resource
                                  JOIN vehicle_type ON vehicle_type.id = required_resource.vehicle_type_id
                                 WHERE required_resource.quantity > (
                                         SELECT count(*) FROM vehicle WHERE vehicle.vehicle_type_id = vehicle_type.id)
                                """).query(String.class).list()).isEmpty();
    }
}
