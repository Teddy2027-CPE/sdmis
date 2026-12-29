package fr.cpe.sdmis.decision.proposal.repository;

import fr.cpe.sdmis.decision.proposal.model.Proposal;

public interface ProposalRepository {

    void saveAndNotify(long incidentId, Proposal proposal);
}
