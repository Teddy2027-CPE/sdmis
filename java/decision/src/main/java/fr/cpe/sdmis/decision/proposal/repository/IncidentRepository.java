package fr.cpe.sdmis.decision.proposal.repository;

import fr.cpe.sdmis.decision.proposal.model.ReportedIncident;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository {

    List<Long> findIdsToProcess();

    Optional<ReportedIncident> findReported(long incidentId);

    boolean markAwaitingValidation(ReportedIncident incident);
}
