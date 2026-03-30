package com.azurcarpark.demo.common.audit.model;

import java.time.Instant;

/**
 * Représentation immuable d'un événement d'audit fonctionnel AzurCarPark.
 *
 * <p>Un événement est émis à chaque opération métier sensible (création, modification
 * de statut, émission financière, rejeu de flux, etc.) et journalisé par
 * {@link com.azurcarpark.demo.common.audit.service.AuditService}.
 *
 * <p>Format de log produit :
 * <pre>
 * AUDIT_EVENT=&lt;eventType&gt; domain=&lt;domain&gt; entityType=&lt;entityType&gt; entityId=&lt;entityId&gt;
 *   entityPublicId=&lt;entityPublicId&gt; action=&lt;action&gt; user=&lt;performedBy&gt;
 *   outcome=&lt;outcome&gt; correlationId=&lt;correlationId&gt; message="&lt;message&gt;"
 * </pre>
 *
 * <p>Exemples d'événements prévus en V1 :
 * <ul>
 *   <li>{@code ENTITY_CREATED} — création d'une entité sensible ;</li>
 *   <li>{@code STATUS_CHANGED} — modification du statut d'activation ;</li>
 *   <li>{@code FINANCIAL_EMISSION} — émission financière ;</li>
 *   <li>{@code FLOW_REPLAY} — rejeu d'un flux d'intégration ;</li>
 *   <li>{@code SENSITIVE_OPERATION} — autre opération à risque métier.</li>
 * </ul>
 *
 * <p>Utiliser les factory methods {@link #success} et {@link #failure} plutôt que le
 * constructeur compact pour garantir le peuplement de {@code performedAt} et {@code outcome}.
 */
public record AuditEvent(
        String eventType,
        String domain,
        String entityType,
        String entityId,
        String entityPublicId,
        String action,
        String performedBy,
        Instant performedAt,
        String correlationId,
        String outcome,
        String message) {

    /**
     * Crée un événement d'audit représentant une opération réussie.
     *
     * @param eventType     type d'événement (ex. {@code "ENTITY_CREATED"})
     * @param domain        domaine fonctionnel (ex. {@code "REFERENTIEL"})
     * @param entityType    type d'entité concernée (ex. {@code "PARKING"})
     * @param entityId      identifiant technique de l'entité
     * @param entityPublicId identifiant public (UUID) de l'entité
     * @param action        action déclenchante (ex. {@code "CREATE"})
     * @param performedBy   identifiant de l'utilisateur ayant déclenché l'action
     * @param correlationId identifiant de corrélation de la requête
     * @param message       message humain décrivant l'événement
     */
    public static AuditEvent success(
            final String eventType,
            final String domain,
            final String entityType,
            final String entityId,
            final String entityPublicId,
            final String action,
            final String performedBy,
            final String correlationId,
            final String message) {
        return new AuditEvent(
                eventType, domain, entityType, entityId, entityPublicId,
                action, performedBy, Instant.now(), correlationId, "SUCCESS", message);
    }

    /**
     * Crée un événement d'audit représentant une opération en échec.
     *
     * @param eventType     type d'événement
     * @param domain        domaine fonctionnel
     * @param entityType    type d'entité concernée
     * @param entityId      identifiant technique de l'entité
     * @param entityPublicId identifiant public (UUID) de l'entité
     * @param action        action déclenchante
     * @param performedBy   identifiant de l'utilisateur
     * @param correlationId identifiant de corrélation de la requête
     * @param message       message décrivant l'échec
     */
    public static AuditEvent failure(
            final String eventType,
            final String domain,
            final String entityType,
            final String entityId,
            final String entityPublicId,
            final String action,
            final String performedBy,
            final String correlationId,
            final String message) {
        return new AuditEvent(
                eventType, domain, entityType, entityId, entityPublicId,
                action, performedBy, Instant.now(), correlationId, "FAILURE", message);
    }
}

