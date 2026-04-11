package com.azurcarpark.demo.integration.model;

/**
 * Statut métier du cycle de vie d'un incident d'équipement.
 *
 * <p>Transitions autorisées :
 * <pre>
 *   DECLARED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED → CLOSED
 *            ↘                           ↘ CANCELLED
 *              CANCELLED
 * </pre>
 *
 * <p>Le statut de transmission vers le prestataire est suivi séparément par
 * {@link PartnerSyncStatus} afin de distinguer le cycle de vie métier du cycle
 * technique de synchronisation.
 *
 * <p>Le statut {@code DECLARED} est le seul attribué à la création.
 * Les transitions ultérieures sont pilotées par les cas d'usage de
 * P2.054 (déclaration et transmission) et P2.055 (mise à jour depuis le partenaire).
 */
public enum MaintenanceIncidentStatus {

    /**
     * Statut initial — incident déclaré en interne, pas encore traité par le prestataire.
     */
    DECLARED,

    /**
     * Prestataire a accusé réception de la demande d'intervention.
     */
    ACKNOWLEDGED,

    /**
     * Intervention en cours chez le prestataire.
     */
    IN_PROGRESS,

    /**
     * Incident résolu — intervention terminée par le prestataire.
     */
    RESOLVED,

    /**
     * Dossier d'incident fermé administrativement après résolution.
     */
    CLOSED,

    /**
     * Incident annulé sans résolution (avant ou après transmission au prestataire).
     */
    CANCELLED
}
