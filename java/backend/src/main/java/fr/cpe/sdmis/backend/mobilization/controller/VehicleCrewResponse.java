package fr.cpe.sdmis.backend.mobilization.controller;

import fr.cpe.sdmis.backend.mobilization.model.CrewDetails;
import fr.cpe.sdmis.backend.mobilization.model.CrewMember;
import fr.cpe.sdmis.backend.mobilization.model.VehicleCrew;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

record VehicleCrewResponse(
        @NotNull Long assignmentId,
        @NotNull Long incidentId,
        @NotNull Long vehicleId,
        @NotNull Integer radioId,
        @NotNull String typeCode,
        @NotNull Boolean departed,
        @NotNull Integer minimumSize,
        @NotNull Integer alertRound,

        @NotNull @Schema(description = "Équipage minimum atteint, ou équipage réduit accepté (RG09)")
        Boolean complete,

        @NotNull Integer pendingAlertCount,

        @NotNull
        @Schema(description = "Places qu'aucun pompier disponible ne peut prendre : l'opérateur doit choisir (UC07 2c)")
        Integer missingFirefighterCount,

        @NotNull List<CrewMemberResponse> members) {

    static VehicleCrewResponse from(CrewDetails details) {
        VehicleCrew crew = details.crew();
        return new VehicleCrewResponse(
                crew.assignmentId(),
                crew.incidentId(),
                crew.vehicleId(),
                crew.radioId(),
                crew.typeCode(),
                crew.departed(),
                crew.minimumSize(),
                crew.alertRound(),
                crew.complete(),
                crew.pendingAlertCount(),
                crew.missingFirefighterCount(),
                details.members().stream().map(CrewMemberResponse::from).toList());
    }

    record CrewMemberResponse(
            @NotNull Long firefighterId,
            @NotNull String firstName,
            @NotNull String lastName) {

        static CrewMemberResponse from(CrewMember member) {
            return new CrewMemberResponse(member.firefighterId(), member.firstName(), member.lastName());
        }
    }
}
