package com.azurcarpark.demo.integration.model;

/**
 * Statut technique de la transmission d'un incident vers un prestataire de maintenance.
 *
 * <p>Ce statut est orthogonal à {@link MaintenanceIncidentStatus} : il décrit
 * uniquement le résultat de la communication sortante, indépendamment
 * du statut métier de l'incident.
 *
 * <p>Règle de traçabilité : toute déclaration reste traçable même si la
 * transmission initiale échoue — le statut {@code FAILED} matérialise cet échec
 * sans supprimer l'incident.
 */
public enum TransmissionStatus {

    /**
     * Aucun prestataire cible assigné, aucune tentative de transmission effectuée.
     * Statut par défaut à la création.
     */
    NONE,

    /**
     * Transmission en cours (ex. retry en attente).
     */
    PENDING,

    /**
     * Transmission réussie — le prestataire a bien reçu la demande.
     * L'identifiant partenaire est disponible dans {@code partnerRequestId}.
     */
    SENT,

    /**
     * Transmission échouée après épuisement des tentatives.
     * L'incident reste traçable ; un rejeu manuel est possible via P2.045.
     */
    FAILED
}

