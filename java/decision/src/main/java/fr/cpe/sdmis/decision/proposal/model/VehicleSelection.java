package fr.cpe.sdmis.decision.proposal.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class VehicleSelection {

    static final int COMPARABLE_DISTANCE_METERS = 1_000;

    private static final Comparator<AvailableVehicle> PREFERENCE = Comparator.comparing(
                    AvailableVehicle::alreadyProposed)
            .thenComparing(AvailableVehicle::distanceMeters)
            .thenComparing(AvailableVehicle::id);

    private final List<AvailableVehicle> remainingVehicles;
    private final List<AvailableVehicle> selectedVehicles = new ArrayList<>();

    private VehicleSelection(List<AvailableVehicle> availableVehicles) {
        remainingVehicles =
                new ArrayList<>(availableVehicles.stream().sorted(PREFERENCE).toList());
    }

    public static Proposal select(List<RequiredVehicles> requiredVehicles, List<AvailableVehicle> availableVehicles) {
        VehicleSelection selection = new VehicleSelection(availableVehicles);
        List<RequiredVehicles> missingVehicles = new ArrayList<>();
        for (RequiredVehicles required : requiredVehicles) {
            int missingCount = required.quantity() - selection.take(required);
            if (missingCount > 0) {
                missingVehicles.add(new RequiredVehicles(required.vehicleTypeCode(), missingCount));
            }
        }
        return new Proposal(List.copyOf(selection.selectedVehicles), List.copyOf(missingVehicles));
    }

    private int take(RequiredVehicles required) {
        int takenCount = 0;
        while (takenCount < required.quantity()) {
            Optional<AvailableVehicle> choice = chooseNext(required.vehicleTypeCode());
            if (choice.isEmpty()) {
                break;
            }
            remainingVehicles.remove(choice.get());
            selectedVehicles.add(choice.get());
            takenCount++;
        }
        return takenCount;
    }

    private Optional<AvailableVehicle> chooseNext(String vehicleTypeCode) {
        List<AvailableVehicle> compatibleVehicles = remainingVehicles.stream()
                .filter(vehicle -> vehicle.typeCode().equals(vehicleTypeCode))
                .toList();
        return compatibleVehicles.stream()
                .findFirst()
                .map(preferred -> compatibleVehicles.stream()
                        .filter(vehicle -> isComparable(vehicle, preferred))
                        .filter(vehicle -> !isLastOfItsStation(vehicle))
                        .findFirst()
                        .orElse(preferred));
    }

    private static boolean isComparable(AvailableVehicle vehicle, AvailableVehicle preferred) {
        return vehicle.alreadyProposed() == preferred.alreadyProposed()
                && vehicle.distanceMeters() - preferred.distanceMeters() <= COMPARABLE_DISTANCE_METERS;
    }

    private boolean isLastOfItsStation(AvailableVehicle vehicle) {
        return remainingVehicles.stream()
                        .filter(other -> other.stationId() == vehicle.stationId())
                        .count()
                == 1;
    }
}
