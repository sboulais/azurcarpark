package com.azurcarpark.demo.integration.log;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Tests unitaires de {@link SoapExchangeLogger}.
 *
 * <p>Instanciation directe sans contexte Spring Boot.
 * Vérifie que la journalisation ne lève pas d'exception pour tous les cas nominaux.
 */
@DisplayName("SoapExchangeLogger — tests unitaires")
class SoapExchangeLoggerTest {

    private final SoapExchangeLogger logger = new SoapExchangeLogger();

    @AfterEach
    void tearDown() {
        CorrelationIdHolder.clear();
    }

    // -------------------------------------------------------------------------
    // Échanges réussis (SUCCESS)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("record — journalise un échange sortant réussi sans exception")
    void record_shouldLogOutboundSuccess_withoutException() {
        final SoapExchange exchange = new SoapExchange(
                "PARTNER_A", "GetParking", SoapExchange.SoapDirection.OUT,
                "200", 42L, "corr-id-123", SoapExchange.SoapResult.SUCCESS, null);

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }

    @Test
    @DisplayName("record — journalise un échange entrant réussi sans exception")
    void record_shouldLogInboundSuccess_withoutException() {
        final SoapExchange exchange = new SoapExchange(
                "PARTNER_B", "ParkingUpdate", SoapExchange.SoapDirection.IN,
                "OK", 15L, "corr-id-456", SoapExchange.SoapResult.SUCCESS, null);

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }

    // -------------------------------------------------------------------------
    // Échanges en échec (FAILURE)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("record — journalise un SOAP FAULT avec message d'erreur sans exception")
    void record_shouldLogSoapFault_withoutException() {
        final SoapExchange exchange = new SoapExchange(
                "PARTNER_A", "GetParking", SoapExchange.SoapDirection.OUT,
                "FAULT", 350L, "corr-id-789", SoapExchange.SoapResult.FAILURE,
                "Service temporarily unavailable");

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }

    @Test
    @DisplayName("record — journalise un échec sans message d'erreur sans exception")
    void record_shouldLogFailureWithNullError_withoutException() {
        final SoapExchange exchange = new SoapExchange(
                "PARTNER_A", "GetParking", SoapExchange.SoapDirection.OUT,
                "TIMEOUT", 5000L, "corr-id-999", SoapExchange.SoapResult.FAILURE, null);

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }

    // -------------------------------------------------------------------------
    // Résolution du correlationId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("record — utilise le correlationId du CorrelationIdHolder si absent de l'échange")
    void record_shouldFallbackToHolder_whenExchangeCorrelationIdIsNull() {
        CorrelationIdHolder.set("holder-corr-id");

        final SoapExchange exchange = new SoapExchange(
                "PARTNER_B", "UpdateParking", SoapExchange.SoapDirection.OUT,
                "OK", 30L, null, SoapExchange.SoapResult.SUCCESS, null);

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }

    @Test
    @DisplayName("record — utilise 'n/a' si le correlationId est absent partout")
    void record_shouldUseNa_whenNoCorrelationId() {
        // CorrelationIdHolder vide, correlationId de l'échange null
        final SoapExchange exchange = new SoapExchange(
                "PARTNER_C", "CheckAvailability", SoapExchange.SoapDirection.OUT,
                "200", 25L, null, SoapExchange.SoapResult.SUCCESS, null);

        assertThatNoException().isThrownBy(() -> logger.record(exchange));
    }
}

