package fr.cpe.sdmis.decision.proposal.model;

import java.util.List;

public record Proposal(List<AvailableVehicle> vehicles, List<RequiredVehicles> missingVehicles) {

    public int firefighterCount() {
        return vehicles.stream().mapToInt(AvailableVehicle::minimumCrew).sum();
    }
}
