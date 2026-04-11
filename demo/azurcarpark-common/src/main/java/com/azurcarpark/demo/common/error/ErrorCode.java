package com.azurcarpark.demo.common.error;

/**
 * Codes d'erreur applicatifs stables exposés dans les réponses API et les logs.
 */
public enum ErrorCode {

    // --- Validation ---
    VALIDATION_ERROR,

    // --- Conflits métier ---
    PARKING_CODE_ALREADY_EXISTS,
    PARKING_SITE_CODE_ALREADY_EXISTS,
    MAINTENANCE_INCIDENT_DUPLICATE_OPEN,

    // --- Ressources absentes ---
    PARKING_NOT_FOUND,
    PARKING_SITE_NOT_FOUND,
    MAINTENANCE_INCIDENT_NOT_FOUND,

    // --- Sécurité ---
    UNAUTHORIZED,
    ACCESS_DENIED,

    // --- Erreurs techniques ---
    INTERNAL_ERROR,
    PARTNER_SOAP_ERROR
}

