package com.azurcarpark.demo.common.error;

import java.time.Instant;
import java.util.List;

/**
 * Contrat JSON unique pour toutes les réponses d'erreur de l'API AzurCarPark.
 * <p>
 * Exemple de réponse sérialisée :
 * <pre>{@code
 * {
 *   "timestamp": "2026-03-29T10:15:00Z",
 *   "status": 409,
 *   "error": "Conflict",
 *   "code": "PARKING_CODE_ALREADY_EXISTS",
 *   "message": "Un parking avec ce code existe déjà.",
 *   "path": "/api/v1/parkings",
 *   "details": []
 * }
 * }</pre>
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        ErrorCode code,
        String message,
        String path,
        List<ApiFieldError> details) {

    /**
     * Fabrique une réponse d'erreur sans détails de champs.
     */
    public static ApiErrorResponse of(
            final int status,
            final String error,
            final ErrorCode code,
            final String message,
            final String path) {
        return new ApiErrorResponse(Instant.now(), status, error, code, message, path, List.of());
    }

    /**
     * Fabrique une réponse d'erreur avec détails de validation par champ.
     */
    public static ApiErrorResponse withDetails(
            final int status,
            final String error,
            final ErrorCode code,
            final String message,
            final String path,
            final List<ApiFieldError> details) {
        return new ApiErrorResponse(Instant.now(), status, error, code, message, path, details);
    }
}

