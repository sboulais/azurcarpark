package com.azurcarpark.demo.common.audit.support;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link AuditorAwareImpl}.
 *
 * <p>Aucun contexte Spring — manipulation directe du {@link SecurityContextHolder}.
 */
class AuditorAwareImplTest {

    private final AuditorAwareImpl auditorAware = new AuditorAwareImpl();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Utilisateur authentifié → retourne son nom d'utilisateur")
    void whenAuthenticated_thenReturnsUsername() {
        final SecurityContext ctx = new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("manager", "password", List.of()));
        SecurityContextHolder.setContext(ctx);

        final Optional<String> auditor = auditorAware.getCurrentAuditor();

        assertThat(auditor).contains("manager");
    }

    @Test
    @DisplayName("Aucun contexte de sécurité → retourne 'system'")
    void whenNoSecurityContext_thenReturnsSystem() {
        SecurityContextHolder.clearContext();

        final Optional<String> auditor = auditorAware.getCurrentAuditor();

        assertThat(auditor).contains(AuditorAwareImpl.SYSTEM_USER);
    }

    @Test
    @DisplayName("Utilisateur anonyme → retourne 'system'")
    void whenAnonymousPrincipal_thenReturnsSystem() {
        final SecurityContext ctx = new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("anonymousUser", null, List.of()));
        SecurityContextHolder.setContext(ctx);

        final Optional<String> auditor = auditorAware.getCurrentAuditor();

        assertThat(auditor).contains(AuditorAwareImpl.SYSTEM_USER);
    }
}

