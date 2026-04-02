package com.azurcarpark.demo.integration.log;

/**
 * Représentation immuable d'un échange SOAP avec un partenaire externe.
 *
 * <p>Portée par {@link SoapExchangeLogger} pour journaliser chaque appel SOAP entrant
 * ou sortant avec les partenaires du module {@code azurcarpark-integration}.
 *
 * <p>Exemple d'usage dans un client SOAP :
 * <pre>{@code
 * long start = System.currentTimeMillis();
 * try {
 *     var response = partnerClient.getParking(request);
 *     soapExchangeLogger.record(new SoapExchange(
 *         "PARTNER_A", "GetParking", SoapDirection.OUT,
 *         "200", System.currentTimeMillis() - start,
 *         CorrelationIdHolder.get(), SoapResult.SUCCESS, null));
 * } catch (Exception e) {
 *     soapExchangeLogger.record(new SoapExchange(
 *         "PARTNER_A", "GetParking", SoapDirection.OUT,
 *         "FAULT", System.currentTimeMillis() - start,
 *         CorrelationIdHolder.get(), SoapResult.FAILURE, e.getMessage()));
 * }
 * }</pre>
 *
 * @param partner       identifiant du partenaire externe (ex. {@code "PARTNER_A"})
 * @param operationType type d'opération SOAP (ex. {@code "GetParking"})
 * @param direction     direction de l'échange ({@link SoapDirection#OUT} par défaut pour les appels sortants)
 * @param statusCode    code de statut retourné par le partenaire (ex. {@code "200"}, {@code "FAULT"})
 * @param durationMs    durée de l'appel en millisecondes
 * @param correlationId identifiant de corrélation de la requête HTTP courante (nullable)
 * @param result        résultat technique de l'échange
 * @param errorMessage  message d'erreur en cas d'échec (nullable)
 */
public record SoapExchange(
        String partner,
        String operationType,
        SoapDirection direction,
        String statusCode,
        long durationMs,
        String correlationId,
        SoapResult result,
        String errorMessage) {

    /**
     * Direction de l'échange SOAP.
     */
    public enum SoapDirection {
        /** Appel sortant vers un partenaire externe. */
        OUT,
        /** Réception entrante depuis un partenaire externe (callback, notification). */
        IN
    }

    /**
     * Résultat technique de l'échange SOAP.
     */
    public enum SoapResult {
        /** Échange traité avec succès. */
        SUCCESS,
        /** Échange en échec (timeout, SOAP FAULT, erreur réseau, etc.). */
        FAILURE
    }
}

