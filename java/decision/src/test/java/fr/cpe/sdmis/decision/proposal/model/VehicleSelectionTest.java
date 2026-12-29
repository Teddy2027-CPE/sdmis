package fr.cpe.sdmis.decision.proposal.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class VehicleSelectionTest {

    private static final long FIRST_STATION = 1;
    private static final long SECOND_STATION = 2;

    @Test
    void choosesTheNearestVehiclesOfEachRequiredType() {
        Proposal proposal = VehicleSelection.select(
                List.of(new RequiredVehicles("FPT", 2), new RequiredVehicles("VSAV", 1)),
                List.of(
                        vehicle(1, FIRST_STATION, "FPT", 3_000),
                        vehicle(2, FIRST_STATION, "FPT", 9_000),
                        vehicle(3, FIRST_STATION, "FPT", 1_500),
                        vehicle(4, FIRST_STATION, "VSAV", 2_000),
                        vehicle(5, FIRST_STATION, "EPA", 100)));

        assertThat(proposal.vehicles()).extracting(AvailableVehicle::id).containsExactly(3L, 1L, 4L);
        assertThat(proposal.missingVehicles()).isEmpty();
        assertThat(proposal.firefighterCount()).isEqualTo(9);
    }

    @Test
    void reportsWhatIsMissing() {
        Proposal proposal = VehicleSelection.select(
                List.of(new RequiredVehicles("FPT", 2), new RequiredVehicles("EPA", 1)),
                List.of(vehicle(1, FIRST_STATION, "FPT", 500)));

        assertThat(proposal.vehicles()).extracting(AvailableVehicle::id).containsExactly(1L);
        assertThat(proposal.missingVehicles())
                .containsExactly(new RequiredVehicles("FPT", 1), new RequiredVehicles("EPA", 1));
    }

    @Test
    void doesNotEmptyAStationWhenAnotherIsAlmostAsClose() {
        Proposal proposal = VehicleSelection.select(
                List.of(new RequiredVehicles("FPT", 1)),
                List.of(
                        vehicle(1, FIRST_STATION, "FPT", 2_000),
                        vehicle(2, SECOND_STATION, "FPT", 2_900),
                        vehicle(3, SECOND_STATION, "VSAV", 2_900)));

        assertThat(proposal.vehicles()).extracting(AvailableVehicle::id).containsExactly(2L);
    }

    @Test
    void emptiesAStationWhenTheOthersAreTooFar() {
        Proposal proposal = VehicleSelection.select(
                List.of(new RequiredVehicles("FPT", 1)),
                List.of(
                        vehicle(1, FIRST_STATION, "FPT", 2_000),
                        vehicle(2, SECOND_STATION, "FPT", 3_001),
                        vehicle(3, SECOND_STATION, "VSAV", 3_001)));

        assertThat(proposal.vehicles()).extracting(AvailableVehicle::id).containsExactly(1L);
    }

    @Test
    void prefersAVehicleThatIsNotProposedElsewhere() {
        AvailableVehicle proposedElsewhere = new AvailableVehicle(1, FIRST_STATION, "FPT", 3, 100, true);
        AvailableVehicle free = vehicle(2, SECOND_STATION, "FPT", 5_000);
        List<RequiredVehicles> oneEngine = List.of(new RequiredVehicles("FPT", 1));

        assertThat(VehicleSelection.select(oneEngine, List.of(proposedElsewhere, free))
                        .vehicles())
                .containsExactly(free);
        assertThat(VehicleSelection.select(oneEngine, List.of(proposedElsewhere))
                        .vehicles())
                .containsExactly(proposedElsewhere);
    }

    private static AvailableVehicle vehicle(long id, long stationId, String typeCode, int distanceMeters) {
        return new AvailableVehicle(id, stationId, typeCode, 3, distanceMeters, false);
    }
}
