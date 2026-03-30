package com.azurcarpark.demo.securite.handler;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import com.azurcarpark.demo.common.error.ApiErrorResponse;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Gestionnaire d'accès refusé personnalisé pour l'API REST AzurCarPark.
 *
 * <p>Invoqué par Spring Security lorsqu'un utilisateur authentifié tente d'accéder
 * à une ressource pour laquelle il ne dispose pas des droits requis.
 *
 * <p>Produit une réponse {@code 403 Forbidden} conforme au contrat JSON standard
 * {@link ApiErrorResponse} défini en P1.003, sans exposer de détails techniques.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(RestAccessDeniedHandler.class);

    private static final String MSG_ACCESS_DENIED = "Accès refusé.";

    private final ObjectMapper objectMapper;

    /**
     * @param objectMapper le sérialiseur JSON Spring configuré (Jackson)
     */
    public RestAccessDeniedHandler(final ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Écrit une réponse {@code 403} au format {@link ApiErrorResponse}.
     *
     * @param request               la requête HTTP entrante
     * @param response              la réponse HTTP à compléter
     * @param accessDeniedException l'exception de contrôle d'accès déclenchante
     */
    @Override
    public void handle(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final AccessDeniedException accessDeniedException) throws IOException {

        final String username = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getName()
                : "anonymous";

        final String correlationId = CorrelationIdHolder.get() != null ? CorrelationIdHolder.get() : "n/a";
        log.warn("SECURITY_EVENT=ACCESS_DENIED outcome=DENIED method={} path={} user={} code=ACCESS_DENIED correlationId={} message=\"Droits insuffisants pour accéder à la ressource\"",
                request.getMethod(), request.getRequestURI(), username, correlationId);

        final ApiErrorResponse body = ApiErrorResponse.of(
                HttpStatus.FORBIDDEN.value(),
                HttpStatus.FORBIDDEN.getReasonPhrase(),
                ErrorCode.ACCESS_DENIED,
                MSG_ACCESS_DENIED,
                request.getRequestURI()
        );

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}

