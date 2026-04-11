package com.azurcarpark.demo.integration.model;

/**
 * Statut métier du cycle de vie d'un incident d'équipement.
 *
 * <p>Transitions autorisées :
 * <pre>
 *   DECLARED → TRANSMITTED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED
 *                                                        ↘ CANCELLED
 *            ↘ CANCELLED
 * </pre>
 *
 * <p>Le statut {@code DECLARED} est le seul attribué à la création.
 * Les transitions ultérieures sont pilotées par les cas d'usage de
 * P2.054 (transmission initiale) et P2.055 (mise à jour depuis le partenaire).
 */
public enum MaintenanceIncidentStatus {

    /**
     * Statut initial — incident déclaré en interne, pas encore transmis au prestataire.
     */
    DECLARED,

    /**
     * Incident transmis au prestataire de maintenance (appel SOAP réussi).
     * L'identifiant partenaire ({@code partnerRequestId}) est renseigné à ce stade.
     */
    TRANSMITTED,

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
     * Incident annulé sans résolution (avant ou après transmission au prestataire).
     */
    CANCELLED
}

