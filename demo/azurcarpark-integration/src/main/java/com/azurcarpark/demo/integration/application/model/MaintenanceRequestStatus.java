package com.azurcarpark.demo.integration.application.model;

/**
 * Vocabulaire interne des statuts d'une demande d'intervention de maintenance.
 *
 * <p>Ce type représente le contrat interne stable de l'application, indépendant
 * du contrat SOAP de chaque partenaire. Chaque adaptateur partenaire traduit le
 * statut SOAP retourné vers cette valeur via son mapper.
 *
 * <p>Correspondance avec le WSDL AAM ({@code MaintenanceStatus}) :
 * les noms sont identiques — la conversion s'effectue via {@code .name()}.
 */
public enum MaintenanceRequestStatus {

    /** Demande reçue par le partenaire, en attente de prise en charge. */
    PENDING,

    /** Demande acceptée — technicien à affecter. */
    ACCEPTED,

    /** Intervention en cours sur le terrain. */
    IN_PROGRESS,

    /** Intervention terminée avec succès. */
    COMPLETED,

    /** Demande rejetée par le partenaire (équipement inconnu, demande invalide, etc.). */
    REJECTED,

    /** Demande annulée. */
    CANCELLED
}

