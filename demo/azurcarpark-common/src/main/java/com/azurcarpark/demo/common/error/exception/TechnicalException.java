package com.azurcarpark.demo.common.error.exception;

import com.azurcarpark.demo.common.error.ErrorCode;

/**
 * Exception levée pour une erreur technique non prévue (HTTP 500).
 * <p>
 * Le message technique est réservé aux logs ; la réponse API expose
 * uniquement {@code "Une erreur technique est survenue."}.
 */
public final class TechnicalException extends AzurCarParkException {

    public TechnicalException(final ErrorCode errorCode, final String message) {
        super(errorCode, message);
    }

    public TechnicalException(final ErrorCode errorCode, final String message, final Throwable cause) {
        super(errorCode, message, cause);
    }
}

