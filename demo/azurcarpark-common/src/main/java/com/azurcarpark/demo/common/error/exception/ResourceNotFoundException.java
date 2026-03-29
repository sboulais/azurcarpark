package com.azurcarpark.demo.common.error.exception;

import com.azurcarpark.demo.common.error.ErrorCode;

/**
 * Exception levée lorsqu'une ressource demandée est introuvable (HTTP 404).
 * <p>
 * Exemple : {@code throw new ResourceNotFoundException(ErrorCode.PARKING_NOT_FOUND, "Parking introuvable.")}
 */
public final class ResourceNotFoundException extends AzurCarParkException {

    public ResourceNotFoundException(final ErrorCode errorCode, final String message) {
        super(errorCode, message);
    }
}

