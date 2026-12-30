package fr.cpe.sdmis.backend.shared.idempotency;

import fr.cpe.sdmis.backend.account.repository.AccountRepository;
import fr.cpe.sdmis.backend.shared.web.ApiPathConfiguration;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
class IdempotencyFilter extends OncePerRequestFilter {

    private static final String KEY_HEADER = "Idempotency-Key";
    private static final String FIREFIGHTER_PATH = ApiPathConfiguration.API_PREFIX + "/me/";

    private final AccountRepository accountRepository;
    private final IdempotencyKeyStore idempotencyKeyStore;
    private final HandlerExceptionResolver handlerExceptionResolver;
    private final TransactionTemplate transaction;
    private final Clock clock;

    IdempotencyFilter(
            AccountRepository accountRepository,
            IdempotencyKeyStore idempotencyKeyStore,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.accountRepository = accountRepository;
        this.idempotencyKeyStore = idempotencyKeyStore;
        this.handlerExceptionResolver = handlerExceptionResolver;
        this.transaction = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || !request.getRequestURI().startsWith(FIREFIGHTER_PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<UUID> key = readKey(request);
        Optional<Long> accountId = Optional.ofNullable(request.getUserPrincipal())
                .flatMap(principal -> accountRepository.findActiveIdByKeycloakSubject(principal.getName()));
        if (key.isEmpty() || accountId.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        byte[] body = request.getInputStream().readAllBytes();
        String methodAndRoute = request.getMethod() + " " + request.getRequestURI();
        IdempotentRequest idempotentRequest = new IdempotentRequest(
                accountId.get(), key.get(), methodAndRoute, computeFingerprint(methodAndRoute, body));
        // La réponse n'est écrite qu'après la validation en base : un échec du commit ne doit pas répondre « 200 ».
        ContentCachingResponseWrapper bufferedResponse = new ContentCachingResponseWrapper(response);
        try {
            transaction.executeWithoutResult(transactionStatus -> {
                answer(idempotentRequest, new RepeatableRequest(request, body), bufferedResponse, chain);
                if (HttpStatusCode.valueOf(bufferedResponse.getStatus()).isError()) {
                    transactionStatus.setRollbackOnly();
                }
            });
        } catch (IdempotencyKeyReusedException exception) {
            handlerExceptionResolver.resolveException(request, bufferedResponse, null, exception);
        }
        bufferedResponse.copyBodyToResponse();
    }

    private void answer(
            IdempotentRequest idempotentRequest,
            HttpServletRequest request,
            ContentCachingResponseWrapper response,
            FilterChain chain) {
        try {
            if (!idempotencyKeyStore.saveIfNew(idempotentRequest, clock.instant())) {
                replay(idempotentRequest, response);
                return;
            }
            chain.doFilter(request, response);
            if (!HttpStatusCode.valueOf(response.getStatus()).isError()) {
                idempotencyKeyStore.saveResponse(
                        idempotentRequest,
                        response.getStatus(),
                        new String(response.getContentAsByteArray(), StandardCharsets.UTF_8));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (ServletException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void replay(IdempotentRequest idempotentRequest, HttpServletResponse response) throws IOException {
        RecordedResponse recordedResponse = idempotencyKeyStore.findResponse(idempotentRequest);
        if (!MessageDigest.isEqual(recordedResponse.requestFingerprint(), idempotentRequest.fingerprint())) {
            throw new IdempotencyKeyReusedException();
        }
        response.setStatus(recordedResponse.httpStatus());
        if (recordedResponse.body() != null) {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getOutputStream().write(recordedResponse.body().getBytes(StandardCharsets.UTF_8));
        }
    }

    private static Optional<UUID> readKey(HttpServletRequest request) {
        try {
            return Optional.ofNullable(request.getHeader(KEY_HEADER)).map(UUID::fromString);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static byte[] computeFingerprint(String methodAndRoute, byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(methodAndRoute.getBytes(StandardCharsets.UTF_8));
            return digest.digest(body);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
