package com.azurcarpark.demo.integration.application.model;

import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link PartnerMaintenanceError}.
 *
 * Instanciation directe, sans contexte Spring.
 */
@DisplayName("PartnerMaintenanceError — tests unitaires")
class PartnerMaintenanceErrorTest {

    @Test
    @DisplayName("doit exposer errorCode et errorMessage via les accesseurs du record")
    void shouldExposeErrorCodeAndMessage() {
        final var error = new PartnerMaintenanceError("UNKNOWN_EQUIPMENT", "Équipement BARRIER-A3 inconnu.");

        assertThat(error.errorCode()).isEqualTo("UNKNOWN_EQUIPMENT");
        assertThat(error.errorMessage()).isEqualTo("Équipement BARRIER-A3 inconnu.");
    }

    @Test
    @DisplayName("from(PartnerMaintenanceFault) doit créer un PartnerMaintenanceError identique à la fault")
    void shouldCreateFromPartnerMaintenanceFault() {
        final var fault = new PartnerMaintenanceFault("DUPLICATE_REQUEST", "Demande déjà en cours.");

        final PartnerMaintenanceError error = PartnerMaintenanceError.from(fault);

        assertThat(error.errorCode()).isEqualTo("DUPLICATE_REQUEST");
        assertThat(error.errorMessage()).isEqualTo("Demande déjà en cours.");
    }

    @Test
    @DisplayName("from(PartnerMaintenanceFault) doit propager tous les codes de fault")
    void shouldConvertAllFaultCodes() {
        final String[] faultCodes = {
            "INVALID_REQUEST", "UNKNOWN_EQUIPMENT", "DUPLICATE_REQUEST",
            "SERVICE_UNAVAILABLE", "TECHNICAL_ERROR"
        };

        for (final String code : faultCodes) {
            final var fault = new PartnerMaintenanceFault(code, "Message pour " + code);
            final PartnerMaintenanceError error = PartnerMaintenanceError.from(fault);

            assertThat(error.errorCode()).isEqualTo(code);
            assertThat(error.errorMessage()).isEqualTo("Message pour " + code);
        }
    }

    @Test
    @DisplayName("doit implémenter l'égalité par valeur (record)")
    void shouldImplementValueEquality() {
        final var error1 = new PartnerMaintenanceError("TECHNICAL_ERROR", "Erreur interne.");
        final var error2 = new PartnerMaintenanceError("TECHNICAL_ERROR", "Erreur interne.");

        assertThat(error1).isEqualTo(error2);
        assertThat(error1.hashCode()).isEqualTo(error2.hashCode());
    }

    @Test
    @DisplayName("doit être un record immuable (pas une exception)")
    void shouldBeARecordNotAnException() {
        final var error = new PartnerMaintenanceError("SERVICE_UNAVAILABLE", "Service indisponible.");

        assertThat(error).isNotInstanceOf(Exception.class);
        assertThat(error).isInstanceOf(Record.class);
    }
}

