package fr.cpe.sdmis.backend.shared.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

public enum ProblemCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(HttpStatus.FORBIDDEN),
    ACCOUNT_NOT_PROVISIONED(HttpStatus.FORBIDDEN),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_FRAME(HttpStatus.BAD_REQUEST),
    UNKNOWN_VEHICLE(HttpStatus.UNPROCESSABLE_CONTENT),
    UNKNOWN_INCIDENT_TYPE(HttpStatus.UNPROCESSABLE_CONTENT),
    PROPOSAL_ALREADY_HANDLED(HttpStatus.CONFLICT),
    VEHICLES_UNAVAILABLE(HttpStatus.CONFLICT),
    INTERVENTION_CHANGED(HttpStatus.CONFLICT),
    INCIDENT_CHANGED(HttpStatus.CONFLICT),
    STATUS_LOCKED(HttpStatus.CONFLICT),
    STALE_VERSION(HttpStatus.CONFLICT),
    ALERT_EXPIRED(HttpStatus.CONFLICT),
    ALERT_ALREADY_HANDLED(HttpStatus.CONFLICT),
    CREW_CHANGED(HttpStatus.CONFLICT),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.UNPROCESSABLE_CONTENT),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ProblemCode(HttpStatus status) {
        this.status = status;
    }

    static ProblemCode fromStatus(HttpStatusCode status) {
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            return RESOURCE_NOT_FOUND;
        }
        return status.is4xxClientError() ? INVALID_REQUEST : INTERNAL_ERROR;
    }

    HttpStatus status() {
        return status;
    }

    String titleKey() {
        return "problem." + name() + ".title";
    }

    String detailKey() {
        return "problem." + name() + ".detail";
    }
}
