package com.azurcarpark.demo.common.error;

/**
 * Détail d'une erreur de validation au niveau d'un champ.
 */
public record ApiFieldError(
        String field,
        Object rejectedValue,
        String message) {
}

