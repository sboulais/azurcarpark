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
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Point d'entrée d'authentification personnalisé pour l'API REST AzurCarPark.
 *
 * <p>Invoqué par Spring Security lorsqu'un consommateur accède à une ressource protégée
 * sans fournir d'identifiants valides (accès anonyme ou identifiants incorrects).
 *
 * <p>Produit une réponse {@code 401 Unauthorized} conforme au contrat JSON standard
 * {@link ApiErrorResponse} défini en P1.003, sans exposer de détails techniques.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    private static final String MSG_UNAUTHORIZED = "Authentification requise.";

    private final ObjectMapper objectMapper;

    /**
     * @param objectMapper le sérialiseur JSON Spring configuré (Jackson)
     */
    public RestAuthenticationEntryPoint(final ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Écrit une réponse {@code 401} au format {@link ApiErrorResponse}.
     *
     * @param request       la requête HTTP entrante
     * @param response      la réponse HTTP à compléter
     * @param authException l'exception d'authentification déclenchante
     */
    @Override
    public void commence(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final AuthenticationException authException) throws IOException {

        final String correlationId = CorrelationIdHolder.get() != null ? CorrelationIdHolder.get() : "n/a";
        log.warn("SECURITY_EVENT=UNAUTHORIZED_ACCESS outcome=FAILED method={} path={} user=anonymous code=UNAUTHORIZED correlationId={} message=\"Accès non authentifié à un endpoint protégé\"",
                request.getMethod(), request.getRequestURI(), correlationId);

        final ApiErrorResponse body = ApiErrorResponse.of(
                HttpStatus.UNAUTHORIZED.value(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                ErrorCode.UNAUTHORIZED,
                MSG_UNAUTHORIZED,
                request.getRequestURI()
        );

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}

