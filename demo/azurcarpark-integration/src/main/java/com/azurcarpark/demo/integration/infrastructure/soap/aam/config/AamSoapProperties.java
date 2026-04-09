package com.azurcarpark.demo.integration.infrastructure.soap.aam.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriétés de configuration du client SOAP AAM — Azur Access Maintenance.
 *
 * <p>Toutes les valeurs sont externalisées via les fichiers de profil Spring Boot
 * ({@code application-dev.yml}, {@code application-integration.yml}, etc.).
 * Aucun secret ne doit être codé en dur dans le code Java.
 *
 * <p>Exemple de configuration ({@code application-dev.yml}) :
 * <pre>{@code
 * integration:
 *   aam:
 *     endpoint-url: https://services.azur-access-maintenance.fr/maintenance/v1
 *     username: azurcarpark-dev
 *     password: ${AAM_PASSWORD:secret-dev}
 *     connect-timeout-ms: 5000
 *     receive-timeout-ms: 15000
 *     max-retries: 2
 *     retry-delay-ms: 500
 * }</pre>
 */
@ConfigurationProperties(prefix = "integration.aam")
public class AamSoapProperties {

    /**
     * URL de l'endpoint SOAP AAM (obligatoire).
     * Exemple : {@code https://services.azur-access-maintenance.fr/maintenance/v1}
     */
    private String endpointUrl;

    /**
     * Identifiant de connexion pour l'authentification Basic HTTP (obligatoire).
     */
    private String username;

    /**
     * Mot de passe pour l'authentification Basic HTTP (obligatoire — ne jamais logger).
     */
    private String password;

    /**
     * Timeout de connexion TCP en millisecondes. Par défaut : 5000 ms.
     */
    private long connectTimeoutMs = 5000L;

    /**
     * Timeout de réception de la réponse SOAP en millisecondes. Par défaut : 15000 ms.
     */
    private long receiveTimeoutMs = 15000L;

    /**
     * Nombre de tentatives supplémentaires après la première en cas d'erreur transitoire.
     * 0 = pas de retry ; 2 = 1 tentative initiale + 2 retries = 3 appels max.
     * Par défaut : 2.
     */
    private int maxRetries = 2;

    /**
     * Délai entre chaque tentative en millisecondes. Par défaut : 500 ms.
     */
    private long retryDelayMs = 500L;

    // -------------------------------------------------------------------------
    // Getters / Setters (requis pour le binding Spring Boot @ConfigurationProperties)
    // -------------------------------------------------------------------------

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public void setEndpointUrl(final String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(final String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(final String password) {
        this.password = password;
    }

    public long getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(final long connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public long getReceiveTimeoutMs() {
        return receiveTimeoutMs;
    }

    public void setReceiveTimeoutMs(final long receiveTimeoutMs) {
        this.receiveTimeoutMs = receiveTimeoutMs;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(final int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public long getRetryDelayMs() {
        return retryDelayMs;
    }

    public void setRetryDelayMs(final long retryDelayMs) {
        this.retryDelayMs = retryDelayMs;
    }
}

