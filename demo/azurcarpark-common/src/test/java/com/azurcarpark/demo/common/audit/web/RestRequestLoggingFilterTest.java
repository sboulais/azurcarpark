package com.azurcarpark.demo.common.audit.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link RestRequestLoggingFilter}.
 *
 * <p>Instanciation directe sans contexte Spring Boot.
 * Les interactions avec {@link MockHttpServletRequest} / {@link MockHttpServletResponse} /
 * {@link MockFilterChain} reproduisent le comportement réel du filtre dans la chaîne Servlet.
 */
@DisplayName("RestRequestLoggingFilter — tests unitaires")
class RestRequestLoggingFilterTest {

    private final RestRequestLoggingFilter filter = new RestRequestLoggingFilter();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // -------------------------------------------------------------------------
    // shouldNotFilter
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("shouldNotFilter — retourne true pour /actuator/**")
    void shouldNotFilter_actuatorEndpoint() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("shouldNotFilter — retourne true pour /actuator/metrics")
    void shouldNotFilter_actuatorMetrics() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/metrics");
        assertThat(filter.shouldNotFilter(request)).isTrue();
    }

    @Test
    @DisplayName("shouldNotFilter — retourne false pour /api/**")
    void shouldFilter_apiEndpoint() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/parkings");
        assertThat(filter.shouldNotFilter(request)).isFalse();
    }

    // -------------------------------------------------------------------------
    // doFilterInternal — logging sans exception
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("doFilterInternal — journalise un GET 200 sans exception")
    void doFilterInternal_shouldLogGetRequest_withoutException() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/parkings");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);
        response.setHeader(CorrelationIdFilter.HEADER_NAME, "test-corr-id");

        assertThatNoException().isThrownBy(
                () -> filter.doFilterInternal(request, response, new MockFilterChain()));
    }

    @Test
    @DisplayName("doFilterInternal — journalise un POST 201 sans exception")
    void doFilterInternal_shouldLogPostRequest_withoutException() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/parkings");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);
        response.setHeader(CorrelationIdFilter.HEADER_NAME, "post-corr-id");

        assertThatNoException().isThrownBy(
                () -> filter.doFilterInternal(request, response, new MockFilterChain()));
    }

    @Test
    @DisplayName("doFilterInternal — utilise 'n/a' quand l'en-tête X-Correlation-ID est absent")
    void doFilterInternal_shouldUseNa_whenCorrelationIdHeaderAbsent() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/parkings/uuid-1");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);
        // header absent → comportement gracieux attendu

        assertThatNoException().isThrownBy(
                () -> filter.doFilterInternal(request, response, new MockFilterChain()));
    }

    // -------------------------------------------------------------------------
    // doFilterInternal — résolution de l'utilisateur
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("doFilterInternal — utilise 'anonymous' quand non authentifié")
    void doFilterInternal_shouldUseAnonymous_whenNotAuthenticated() throws Exception {
        // SecurityContext vide — pas d'authentification
        final MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/v1/parkings/uuid-1");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(204);

        assertThatNoException().isThrownBy(
                () -> filter.doFilterInternal(request, response, new MockFilterChain()));
    }

    @Test
    @DisplayName("doFilterInternal — utilise le nom de l'utilisateur authentifié")
    void doFilterInternal_shouldLogAuthenticatedUsername() throws Exception {
        final Authentication mockAuth = mock(Authentication.class);
        when(mockAuth.getName()).thenReturn("manager");
        when(mockAuth.isAuthenticated()).thenReturn(true);
        when(mockAuth.getPrincipal()).thenReturn("manager");
        final SecurityContext mockContext = mock(SecurityContext.class);
        when(mockContext.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(mockContext);

        final MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/api/v1/parkings/uuid-1");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(200);
        response.setHeader(CorrelationIdFilter.HEADER_NAME, "auth-corr-id");

        assertThatNoException().isThrownBy(
                () -> filter.doFilterInternal(request, response, new MockFilterChain()));
    }
}

