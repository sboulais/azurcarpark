package com.azurcarpark.demo.integration.model;

/**
 * Statut technique de synchronisation d'un incident d'équipement avec un prestataire de maintenance.
 *
 * <p>Ce statut est orthogonal à {@link MaintenanceIncidentStatus} : il décrit
 * uniquement le résultat de la communication sortante vers le partenaire,
 * indépendamment du statut métier de l'incident.
 *
 * <p>Règle de traçabilité : toute déclaration reste persistée même si la
 * transmission initiale échoue — {@code FAILED} matérialise l'échec sans supprimer l'incident,
 * ce qui rend possible un rejeu manuel ultérieur (P2.045).
 *
 * <p>Transitions :
 * <pre>
 *   NOT_SENT → SENT → ACKNOWLEDGED
 *           ↘ FAILED
 * </pre>
 */
public enum PartnerSyncStatus {

    /**
     * Aucune transmission effectuée vers le prestataire.
     * Statut par défaut à la création de l'incident.
     */
    NOT_SENT,

    /**
     * Transmission réussie — le prestataire a reçu la demande d'intervention.
     * L'identifiant partenaire est disponible dans {@code partnerRequestId}.
     */
    SENT,

    /**
     * Le prestataire a explicitement accusé réception de la demande.
     */
    ACKNOWLEDGED,

    /**
     * Transmission échouée après épuisement des tentatives.
     * L'incident reste traçable ; un rejeu est possible via P2.045.
     */
    FAILED
}

