package fr.cpe.sdmis.backend.account.model;

import fr.cpe.sdmis.backend.shared.error.BusinessException;
import fr.cpe.sdmis.backend.shared.error.ProblemCode;

public class AccountNotProvisionedException extends BusinessException {

    public AccountNotProvisionedException() {
        super(ProblemCode.ACCOUNT_NOT_PROVISIONED);
    }
}
