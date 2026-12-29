package fr.cpe.sdmis.backend.shared.error;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

@Component
class ProblemFactory {

    private static final URI UNSPECIFIED_TYPE = URI.create("about:blank");
    private static final String CODE_PROPERTY = "code";

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;

    ProblemFactory(MessageSource messageSource, LocaleResolver localeResolver) {
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
    }

    ProblemDetail create(ProblemCode problemCode, HttpServletRequest request, String... detailArguments) {
        return create(problemCode, problemCode.status(), request, detailArguments);
    }

    ProblemDetail create(
            ProblemCode problemCode, HttpStatusCode status, HttpServletRequest request, String... detailArguments) {
        Locale language = localeResolver.resolveLocale(request);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                status, messageSource.getMessage(problemCode.detailKey(), detailArguments, language));
        problemDetail.setType(UNSPECIFIED_TYPE);
        problemDetail.setTitle(messageSource.getMessage(problemCode.titleKey(), null, language));
        problemDetail.setProperty(CODE_PROPERTY, problemCode.name());
        return problemDetail;
    }
}
