package com.azurcarpark.demo.integration.application.model;

/**
 * Vocabulaire interne des niveaux de criticité d'un incident de maintenance.
 *
 * <p>Ce type représente le contrat interne stable de l'application, indépendant
 * du contrat SOAP de chaque partenaire. Chaque adaptateur partenaire traduit ces
 * valeurs vers le type SOAP correspondant via son mapper.
 *
 * <p>Correspondance avec le WSDL AAM ({@code Severity}) :
 * les noms sont identiques — la conversion s'effectue via {@code .name()}.
 */
public enum MaintenanceSeverity {

    /** Incident mineur, pas d'urgence — intervention planifiable. */
    LOW,

    /** Impact limité — intervention à planifier dans les délais normaux. */
    MEDIUM,

    /** Impact fort — intervention prioritaire requise. */
    HIGH,

    /** Blocage total — intervention immédiate nécessaire. */
    CRITICAL
}

