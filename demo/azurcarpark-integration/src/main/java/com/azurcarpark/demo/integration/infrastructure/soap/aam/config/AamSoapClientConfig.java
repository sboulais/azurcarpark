package com.azurcarpark.demo.integration.infrastructure.soap.aam.config;

import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.AamMaintenancePortType;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.configuration.security.AuthorizationPolicy;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Spring du client SOAP CXF pour AAM — Azur Access Maintenance.
 *
 * <p>Crée un bean {@link AamMaintenancePortType} (proxy CXF) configuré avec :
 * <ul>
 *   <li>l'URL de l'endpoint partenaire ;</li>
 *   <li>les timeouts de connexion et de réception ;</li>
 *   <li>l'authentification Basic HTTP (credentials externalisés).</li>
 * </ul>
 *
 * <p>Ce bean est injecté dans {@code AamMaintenanceAdapter} et n'est jamais
 * exposé hors du module {@code azurcarpark-integration}.
 *
 * <p>Pour remplacer le partenaire AAM par un futur prestataire, créer une configuration
 * analogue dans {@code infrastructure.soap.<partenaire>.config/} sans modifier ce fichier.
 */
@Configuration
@EnableConfigurationProperties(AamSoapProperties.class)
public class AamSoapClientConfig {

    /**
     * Crée le proxy CXF pour l'interface {@link AamMaintenancePortType}.
     *
     * <p>La configuration appliquée (timeouts, auth) est entièrement pilotée par
     * {@link AamSoapProperties} — aucun secret en dur dans ce code.
     *
     * @param props propriétés externalisées du client AAM
     * @return le proxy CXF prêt à l'emploi
     */
    @Bean
    public AamMaintenancePortType aamMaintenancePort(final AamSoapProperties props) {
        final JaxWsProxyFactoryBean factory = new JaxWsProxyFactoryBean();
        factory.setServiceClass(AamMaintenancePortType.class);
        factory.setAddress(props.getEndpointUrl());

        final AamMaintenancePortType port = (AamMaintenancePortType) factory.create();

        // Récupération du conduit HTTP sous-jacent pour configurer timeouts et auth
        final Client client = ClientProxy.getClient(port);
        final HTTPConduit conduit = (HTTPConduit) client.getConduit();

        // --- Timeouts ---
        final HTTPClientPolicy httpPolicy = new HTTPClientPolicy();
        httpPolicy.setConnectionTimeout(props.getConnectTimeoutMs());
        httpPolicy.setReceiveTimeout(props.getReceiveTimeoutMs());
        conduit.setClient(httpPolicy);

        // --- Authentification Basic HTTP ---
        // Le mot de passe est externalisé et ne doit jamais apparaître dans les logs.
        final AuthorizationPolicy authPolicy = new AuthorizationPolicy();
        authPolicy.setUserName(props.getUsername());
        authPolicy.setPassword(props.getPassword());
        authPolicy.setAuthorizationType("Basic");
        conduit.setAuthorization(authPolicy);

        return port;
    }
}

