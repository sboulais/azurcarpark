package com.azurcarpark.demo.common.error.exception;

import com.azurcarpark.demo.common.error.ErrorCode;

/**
 * Exception levée lors d'une erreur de validation fonctionnelle (HTTP 400).
 * <p>
 * À distinguer des erreurs de validation de bean ({@code @Valid}) traitées
 * automatiquement via {@code MethodArgumentNotValidException}.
 */
public final class FunctionalValidationException extends AzurCarParkException {

    public FunctionalValidationException(final ErrorCode errorCode, final String message) {
        super(errorCode, message);
    }
}

