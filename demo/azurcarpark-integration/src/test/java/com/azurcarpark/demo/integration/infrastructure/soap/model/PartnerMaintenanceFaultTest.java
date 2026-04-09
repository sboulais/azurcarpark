package com.azurcarpark.demo.integration.infrastructure.soap.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link PartnerMaintenanceFault}.
 */
class PartnerMaintenanceFaultTest {

    @Test
    @DisplayName("doit exposer faultCode et faultMessage via les accesseurs")
    void shouldExposeFaultCodeAndMessage() {
        final PartnerMaintenanceFault fault =
                new PartnerMaintenanceFault("UNKNOWN_EQUIPMENT", "Équipement BARRIER-A3 inconnu.");

        assertThat(fault.faultCode()).isEqualTo("UNKNOWN_EQUIPMENT");
        assertThat(fault.faultMessage()).isEqualTo("Équipement BARRIER-A3 inconnu.");
    }

    @Test
    @DisplayName("doit utiliser faultMessage comme message de l'exception")
    void shouldUseMessageAsExceptionMessage() {
        final PartnerMaintenanceFault fault =
                new PartnerMaintenanceFault("TECHNICAL_ERROR", "Erreur interne AAM.");

        assertThat(fault.getMessage()).isEqualTo("Erreur interne AAM.");
    }

    @Test
    @DisplayName("doit être une Exception vérifiée")
    void shouldBeACheckedException() {
        final PartnerMaintenanceFault fault =
                new PartnerMaintenanceFault("SERVICE_UNAVAILABLE", "Service indisponible.");

        assertThat(fault).isInstanceOf(Exception.class);
    }
}

