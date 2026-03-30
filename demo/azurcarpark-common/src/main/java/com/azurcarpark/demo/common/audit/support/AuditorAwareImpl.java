package com.azurcarpark.demo.common.audit.support;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Fournit l'auditeur courant pour Spring Data JPA Auditing.
 *
 * <p>Retourne le nom de l'utilisateur authentifié s'il est disponible,
 * ou la valeur technique {@value #SYSTEM_USER} en l'absence de contexte de sécurité.
 *
 * <p>Référencé par {@link com.azurcarpark.demo.common.audit.config.JpaAuditingConfig}
 * via {@code auditorAwareRef = "auditorAwareImpl"}.
 */
@Component
public class AuditorAwareImpl implements AuditorAware<String> {

    static final String SYSTEM_USER = "system";
    private static final String ANONYMOUS_PRINCIPAL = "anonymousUser";

    @Override
    public Optional<String> getCurrentAuditor() {
        final Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && !ANONYMOUS_PRINCIPAL.equals(authentication.getPrincipal())) {
            return Optional.of(authentication.getName());
        }
        return Optional.of(SYSTEM_USER);
    }
}

