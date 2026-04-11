package com.azurcarpark.demo.integration.application.model;

/**
 * Vocabulaire interne des types d'incidents de maintenance de barrières.
 *
 * <p>Ce type représente le contrat interne stable de l'application, indépendant
 * du contrat SOAP de chaque partenaire. Chaque adaptateur partenaire traduit ces
 * valeurs vers le type SOAP correspondant via son mapper.
 *
 * <p>Correspondance avec le WSDL AAM ({@code IncidentType}) :
 * les noms sont identiques — la conversion s'effectue via {@code .name()}.
 */
public enum MaintenanceIncidentType {

    /** Barrière bloquée en position ouverte. */
    BARRIER_STUCK_OPEN,

    /** Barrière bloquée en position fermée. */
    BARRIER_STUCK_CLOSED,

    /** Barrière physiquement endommagée. */
    BARRIER_DAMAGED,

    /** Panne de capteur de détection. */
    SENSOR_FAILURE,

    /** Autre type d'incident non catégorisé. */
    OTHER
}

