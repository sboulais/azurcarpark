package com.azurcarpark.demo.common.audit.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtre HTTP journalisant les appels REST entrants selon la convention P1.007.
 *
 * <p>Format de log produit :
 * <pre>
 * event=REST_CALL correlationId={id} method={method} path={path} status={status} durationMs={duration} user={user}
 * </pre>
 *
 * <p>Les endpoints Actuator ({@code /actuator/**}) sont exclus pour éviter le bruit.
 *
 * <p>L'identifiant de corrélation est lu depuis l'en-tête de réponse
 * {@value CorrelationIdFilter#HEADER_NAME} injecté par {@link CorrelationIdFilter}.
 * Cette lecture depuis la réponse est fiable quel que soit l'ordre d'exécution
 * des filtres vis-à-vis de {@link CorrelationIdFilter}.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class RestRequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RestRequestLoggingFilter.class);
    private static final String ACTUATOR_PREFIX = "/actuator";

    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        return request.getRequestURI().startsWith(ACTUATOR_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {

        final long startTime = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            logRestCall(request, response, System.currentTimeMillis() - startTime);
        }
    }

    private void logRestCall(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final long durationMs) {
        log.info(
                "event=REST_CALL correlationId={} method={} path={} status={} durationMs={} user={}",
                resolveCorrelationId(response),
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                durationMs,
                resolveUser());
    }

    /**
     * Lit le correlationId depuis l'en-tête de réponse positionné par {@link CorrelationIdFilter}.
     * Retourne {@code "n/a"} si absent.
     */
    private static String resolveCorrelationId(final HttpServletResponse response) {
        final String header = response.getHeader(CorrelationIdFilter.HEADER_NAME);
        return (header != null && !header.isBlank()) ? header : "n/a";
    }

    /**
     * Résout l'utilisateur courant depuis le contexte Spring Security.
     * Retourne {@code "anonymous"} si non authentifié.
     */
    private static String resolveUser() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return authentication.getName();
        }
        return "anonymous";
    }
}

