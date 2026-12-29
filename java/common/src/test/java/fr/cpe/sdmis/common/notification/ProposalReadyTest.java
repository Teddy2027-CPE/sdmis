package fr.cpe.sdmis.common.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProposalReadyTest {

    @Test
    void describesAProposal() {
        assertThat(new ProposalReady(456).toJson()).isEqualTo("{\"v\":1,\"interventionId\":456}");
    }
}
