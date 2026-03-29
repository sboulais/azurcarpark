package com.azurcarpark.demo.common.error.exception;

import com.azurcarpark.demo.common.error.ErrorCode;

/**
 * Classe de base scellée pour toutes les exceptions applicatives AzurCarPark.
 * <p>
 * Utiliser le pattern matching exhaustif sur ses sous-types dans le handler :
 * <pre>{@code
 * switch (ex) {
 *     case ResourceNotFoundException e     -> ...
 *     case BusinessConflictException e     -> ...
 *     case FunctionalValidationException e -> ...
 *     case TechnicalException e            -> ...
 * }
 * }</pre>
 */
public sealed class AzurCarParkException extends RuntimeException
        permits BusinessConflictException, ResourceNotFoundException, FunctionalValidationException, TechnicalException {

    private final ErrorCode errorCode;

    protected AzurCarParkException(final ErrorCode errorCode, final String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected AzurCarParkException(final ErrorCode errorCode, final String message, final Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}

