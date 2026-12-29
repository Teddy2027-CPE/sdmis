package fr.cpe.sdmis.backend.shared.error;

import fr.cpe.sdmis.common.frame.InvalidFrameException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ProblemFactory problemFactory;

    ApiExceptionHandler(ProblemFactory problemFactory) {
        this.problemFactory = problemFactory;
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> handleAuthenticationFailure(HttpServletRequest request) {
        return ResponseEntity.status(ProblemCode.UNAUTHENTICATED.status())
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problemFactory.create(ProblemCode.UNAUTHENTICATED, request));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail handleAccessDenied(HttpServletRequest request) {
        return problemFactory.create(ProblemCode.ACCESS_DENIED, request);
    }

    @ExceptionHandler
    ProblemDetail handleBusinessFailure(BusinessException exception, HttpServletRequest request) {
        return problemFactory.create(exception.problemCode(), request, exception.detailArguments());
    }

    @ExceptionHandler
    ProblemDetail handleInvalidFrame(InvalidFrameException exception, HttpServletRequest request) {
        return problemFactory.create(
                ProblemCode.INVALID_FRAME, request, exception.error().name());
    }

    @ExceptionHandler
    ProblemDetail handleUnexpectedFailure(Exception exception, HttpServletRequest request) {
        LOGGER.error("Unexpected failure", exception);
        return problemFactory.create(ProblemCode.INTERNAL_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problemDetail = problemFactory.create(
                ProblemCode.fromStatus(status), status, ((ServletWebRequest) request).getRequest());
        return super.handleExceptionInternal(exception, problemDetail, headers, status, request);
    }
}
