package fr.cpe.sdmis.common.firefighter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FirefighterStatusTest {

    @ParameterizedTest
    @CsvSource({"UNAVAILABLE, true", "AVAILABLE, true", "ALERTED, false", "MOBILIZED, false"})
    void letsTheFirefighterChangeOnlyAStatusTheyChose(FirefighterStatus status, boolean expected) {
        assertThat(status.isEditable()).isEqualTo(expected);
    }
}
