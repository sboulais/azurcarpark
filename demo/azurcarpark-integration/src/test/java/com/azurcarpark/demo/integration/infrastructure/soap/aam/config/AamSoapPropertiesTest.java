package com.azurcarpark.demo.integration.infrastructure.soap.aam.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link AamSoapProperties}.
 *
 * <p>Instanciation directe — vérifie le contrat getters/setters et les valeurs par défaut.
 * Aucun contexte Spring n'est nécessaire.
 */
@DisplayName("AamSoapProperties — tests unitaires")
class AamSoapPropertiesTest {

    @Test
    @DisplayName("doit stocker et restituer correctement toutes les propriétés")
    void shouldStoreAndReturnAllProperties() {
        final AamSoapProperties props = new AamSoapProperties();
        props.setEndpointUrl("https://services.azur-access-maintenance.fr/maintenance/v1");
        props.setUsername("azurcarpark-test");
        props.setPassword("secret-test");
        props.setConnectTimeoutMs(3000L);
        props.setReceiveTimeoutMs(10000L);
        props.setMaxRetries(3);
        props.setRetryDelayMs(1000L);

        assertThat(props.getEndpointUrl())
                .isEqualTo("https://services.azur-access-maintenance.fr/maintenance/v1");
        assertThat(props.getUsername()).isEqualTo("azurcarpark-test");
        assertThat(props.getPassword()).isEqualTo("secret-test");
        assertThat(props.getConnectTimeoutMs()).isEqualTo(3000L);
        assertThat(props.getReceiveTimeoutMs()).isEqualTo(10000L);
        assertThat(props.getMaxRetries()).isEqualTo(3);
        assertThat(props.getRetryDelayMs()).isEqualTo(1000L);
    }

    @Test
    @DisplayName("doit appliquer les valeurs par défaut")
    void shouldApplyDefaultValues() {
        final AamSoapProperties props = new AamSoapProperties();

        assertThat(props.getConnectTimeoutMs()).isEqualTo(5000L);
        assertThat(props.getReceiveTimeoutMs()).isEqualTo(15000L);
        assertThat(props.getMaxRetries()).isEqualTo(2);
        assertThat(props.getRetryDelayMs()).isEqualTo(500L);
    }

    @Test
    @DisplayName("doit retourner null pour les champs obligatoires non initialisés")
    void shouldReturnNullForUninitializedMandatoryFields() {
        final AamSoapProperties props = new AamSoapProperties();

        assertThat(props.getEndpointUrl()).isNull();
        assertThat(props.getUsername()).isNull();
        assertThat(props.getPassword()).isNull();
    }
}

