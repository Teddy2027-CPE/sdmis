package fr.cpe.sdmis.backend.intervention.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class ProposalAlreadyHandledException extends BusinessException {

    public ProposalAlreadyHandledException() {
        super(ProblemCode.PROPOSAL_ALREADY_HANDLED);
    }
}
