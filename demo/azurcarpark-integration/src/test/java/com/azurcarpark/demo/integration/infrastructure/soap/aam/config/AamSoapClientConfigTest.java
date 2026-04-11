package com.azurcarpark.demo.integration.infrastructure.soap.aam.config;

import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.AamMaintenancePortType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Tests unitaires de {@link AamSoapClientConfig}.
 *
 * <p>Instanciation directe sans contexte Spring — vérifie que le bean factory
 * produit un proxy CXF non null correctement configuré.
 */
@DisplayName("AamSoapClientConfig — tests unitaires")
class AamSoapClientConfigTest {

    private final AamSoapClientConfig config = new AamSoapClientConfig();

    private AamSoapProperties buildProps() {
        final AamSoapProperties props = new AamSoapProperties();
        props.setEndpointUrl("http://localhost:9999/aam/maintenance/v1");
        props.setUsername("azurcarpark-test");
        props.setPassword("secret-test");
        props.setConnectTimeoutMs(5000L);
        props.setReceiveTimeoutMs(15000L);
        props.setMaxRetries(2);
        props.setRetryDelayMs(0L);
        return props;
    }

    @Test
    @DisplayName("doit créer un proxy AamMaintenancePortType non null")
    void shouldCreateNonNullPort() {
        assertThatNoException().isThrownBy(() -> {
            final AamMaintenancePortType port = config.aamMaintenancePort(buildProps());
            assertThat(port).isNotNull();
        });
    }

    @Test
    @DisplayName("doit créer un proxy de type AamMaintenancePortType")
    void shouldCreateProxyImplementingPortType() {
        assertThatNoException().isThrownBy(() -> {
            final AamMaintenancePortType port = config.aamMaintenancePort(buildProps());
            assertThat(port).isInstanceOf(AamMaintenancePortType.class);
        });
    }
}

