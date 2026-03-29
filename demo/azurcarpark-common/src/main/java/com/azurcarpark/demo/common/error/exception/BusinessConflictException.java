package com.azurcarpark.demo.common.error.exception;

import com.azurcarpark.demo.common.error.ErrorCode;

/**
 * Exception levée lors d'un conflit métier (HTTP 409).
 * <p>
 * Exemple : {@code throw new BusinessConflictException(ErrorCode.PARKING_CODE_ALREADY_EXISTS, "Un parking avec ce code existe déjà.")}
 */
public final class BusinessConflictException extends AzurCarParkException {

    public BusinessConflictException(final ErrorCode errorCode, final String message) {
        super(errorCode, message);
    }
}

