package fr.cpe.sdmis.common.firefighter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContractValuesTest {

    @Test
    void alertStatusesKeepTheNamesOfTheContract() {
        assertThat(AlertStatus.values())
                .extracting(AlertStatus::name)
                .containsExactly("SENT", "ACCEPTED", "DECLINED", "EXPIRED", "CANCELLED");
    }

    @Test
    void mobilePlatformsKeepTheNamesOfTheContract() {
        assertThat(MobilePlatform.values()).extracting(MobilePlatform::name).containsExactly("ANDROID", "IOS");
    }
}
