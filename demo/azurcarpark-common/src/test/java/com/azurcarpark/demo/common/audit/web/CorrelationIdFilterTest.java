package com.azurcarpark.demo.common.audit.web;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link CorrelationIdFilter}.
 *
 * <p>Aucun contexte Spring — utilisation de mocks servlet.
 */
class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void tearDown() {
        MDC.clear();
        CorrelationIdHolder.clear();
    }

    // -------------------------------------------------------------------------
    // Génération et réutilisation du correlationId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Sans en-tête X-Correlation-ID → génère un UUID et le renvoie en réponse")
    void whenNoHeader_thenGeneratesUuidAndSetsResponseHeader() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, new MockFilterChain());

        final String responseHeader = response.getHeader(CorrelationIdFilter.HEADER_NAME);
        assertThat(responseHeader)
                .isNotBlank()
                .matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }

    @Test
    @DisplayName("Avec en-tête X-Correlation-ID → le réutilise tel quel dans la réponse")
    void whenHeaderPresent_thenReusesItInResponse() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER_NAME, "my-correlation-id");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, new MockFilterChain());

        assertThat(response.getHeader(CorrelationIdFilter.HEADER_NAME))
                .isEqualTo("my-correlation-id");
    }

    // -------------------------------------------------------------------------
    // Disponibilité dans le MDC et le holder pendant le traitement
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("correlationId disponible dans le MDC pendant le traitement de la requête")
    void whenFiltering_thenCorrelationIdAvailableInMdc() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER_NAME, "test-corr-id");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] capturedMdcValue = {null};
        final FilterChain capturingChain = (req, res) ->
                capturedMdcValue[0] = MDC.get(CorrelationIdFilter.MDC_KEY);

        filter.doFilterInternal(request, response, capturingChain);

        assertThat(capturedMdcValue[0]).isEqualTo("test-corr-id");
    }

    @Test
    @DisplayName("correlationId disponible dans le CorrelationIdHolder pendant le traitement")
    void whenFiltering_thenCorrelationIdAvailableInHolder() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER_NAME, "holder-corr-id");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] capturedHolder = {null};
        final FilterChain capturingChain = (req, res) ->
                capturedHolder[0] = CorrelationIdHolder.get();

        filter.doFilterInternal(request, response, capturingChain);

        assertThat(capturedHolder[0]).isEqualTo("holder-corr-id");
    }

    // -------------------------------------------------------------------------
    // Nettoyage après la requête
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Le MDC et le CorrelationIdHolder sont nettoyés après la requête")
    void afterFilter_thenMdcAndHolderAreCleared() throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER_NAME, "to-be-cleaned");
        final MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, new MockFilterChain());

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
        assertThat(CorrelationIdHolder.get()).isNull();
    }

    @Test
    @DisplayName("Le nettoyage est effectué même si la chaîne de filtres lève une exception")
    void whenFilterChainThrows_thenMdcAndHolderStillCleared() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final MockHttpServletResponse response = new MockHttpServletResponse();

        final FilterChain failingChain = (req, res) -> {
            throw new RuntimeException("Erreur dans la chaîne");
        };

        try {
            filter.doFilterInternal(request, response, failingChain);
        } catch (Exception ignored) {
            // exception attendue
        }

        assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
        assertThat(CorrelationIdHolder.get()).isNull();
    }
}

