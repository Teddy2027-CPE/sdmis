package fr.cpe.sdmis.common.incident;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IncidentStatusTest {

    @ParameterizedTest
    @CsvSource({
        "REPORTED, true",
        "AWAITING_VALIDATION, true",
        "IN_PROGRESS, true",
        "RESOLVED, true",
        "CLOSED, false",
        "CANCELLED, false"
    })
    void isOpenUntilClosedOrCancelled(IncidentStatus status, boolean isOpen) {
        assertThat(status.isOpen()).isEqualTo(isOpen);
    }
}
