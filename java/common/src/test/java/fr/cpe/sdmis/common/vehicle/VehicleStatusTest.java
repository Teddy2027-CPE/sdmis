package fr.cpe.sdmis.common.vehicle;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VehicleStatusTest {

    @ParameterizedTest
    @CsvSource({
        "AVAILABLE, false",
        "DISPATCHED, true",
        "EN_ROUTE, true",
        "ON_SITE, true",
        "RETURNING, true",
        "UNAVAILABLE, false"
    })
    void knowsWhetherTheVehicleIsOnAnIntervention(VehicleStatus status, boolean expected) {
        assertThat(status.isOnIntervention()).isEqualTo(expected);
    }
}
