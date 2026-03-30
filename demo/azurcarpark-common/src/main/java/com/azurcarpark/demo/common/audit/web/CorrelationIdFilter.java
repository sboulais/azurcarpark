package com.azurcarpark.demo.common.audit.web;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filtre HTTP responsable de la corrélation des logs techniques et fonctionnels.
 *
 * <p>Pour chaque requête entrante :
 * <ol>
 *   <li>Si l'en-tête {@value #HEADER_NAME} est fourni et non vide, il est réutilisé ;</li>
 *   <li>Sinon, un UUID v4 est généré ;</li>
 *   <li>L'identifiant est injecté dans le MDC (clé {@value #MDC_KEY}) pour les logs ;</li>
 *   <li>Il est stocké dans {@link CorrelationIdHolder} pour les composants non-web ;</li>
 *   <li>Il est renvoyé au client via l'en-tête de réponse {@value #HEADER_NAME}.</li>
 * </ol>
 *
 * <p>Le MDC et le holder sont systématiquement nettoyés en fin de traitement
 * (bloc {@code finally}) pour éviter les fuites entre requêtes.
 */
@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    /** Nom de l'en-tête HTTP portant l'identifiant de corrélation. */
    public static final String HEADER_NAME = "X-Correlation-ID";

    /** Clé MDC sous laquelle le {@code correlationId} est disponible dans les logs. */
    public static final String MDC_KEY = "correlationId";

    @Override
    protected void doFilterInternal(
            final HttpServletRequest request,
            final HttpServletResponse response,
            final FilterChain filterChain) throws ServletException, IOException {

        final String correlationId = resolveCorrelationId(request);

        CorrelationIdHolder.set(correlationId);
        MDC.put(MDC_KEY, correlationId);
        response.setHeader(HEADER_NAME, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
            CorrelationIdHolder.clear();
        }
    }

    private String resolveCorrelationId(final HttpServletRequest request) {
        final String header = request.getHeader(HEADER_NAME);
        return (header != null && !header.isBlank()) ? header : UUID.randomUUID().toString();
    }
}

