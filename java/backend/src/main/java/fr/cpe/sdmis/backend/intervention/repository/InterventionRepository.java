package fr.cpe.sdmis.backend.intervention.repository;

import fr.cpe.sdmis.backend.intervention.model.ActiveIntervention;
import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface InterventionRepository {

    List<ProposedIntervention> findAllProposed();

    List<ProposedIntervention> findProposedWithoutAnnouncement();

    boolean lockIfExists(long interventionId);

    Optional<ProposedIntervention> findProposed(long interventionId);

    boolean hasProposal(long incidentId);

    void validate(long interventionId, long operatorId, Instant validatedAt);

    void reject(long interventionId);

    long createManual(long incidentId, long operatorId, Instant validatedAt);

    Set<Long> findActiveVehicleIds(long interventionId);

    Optional<ActiveIntervention> findActive(long interventionId);

    void cancelAssignments(long interventionId);

    void completeOrCancelIfNobodyWorks(long interventionId, Instant endedAt);

    void assignOnly(long interventionId, Set<Long> vehicleIds);
}
