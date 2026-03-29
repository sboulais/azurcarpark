package com.azurcarpark.demo.common.error;

import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.FunctionalValidationException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Handler global des exceptions — centralise toutes les réponses d'erreur API.
 * <p>
 * Règle : le client reçoit un message fonctionnel propre ; les détails techniques
 * (stacktrace, message interne) sont réservés aux logs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String MSG_INVALID_REQUEST = "La requête est invalide.";
    private static final String MSG_ACCESS_DENIED    = "Accès refusé.";
    private static final String MSG_TECHNICAL_ERROR  = "Une erreur technique est survenue.";

    // -------------------------------------------------------------------------
    // Exceptions métier
    // -------------------------------------------------------------------------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
            final ResourceNotFoundException ex, final HttpServletRequest request) {
        log.warn("Ressource introuvable [{}] path={} message={}",
                ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of(
                        HttpStatus.NOT_FOUND.value(),
                        HttpStatus.NOT_FOUND.getReasonPhrase(),
                        ex.getErrorCode(),
                        ex.getMessage(),
                        request.getRequestURI()
                ));
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessConflict(
            final BusinessConflictException ex, final HttpServletRequest request) {
        log.warn("Conflit métier [{}] path={} message={}",
                ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of(
                        HttpStatus.CONFLICT.value(),
                        HttpStatus.CONFLICT.getReasonPhrase(),
                        ex.getErrorCode(),
                        ex.getMessage(),
                        request.getRequestURI()
                ));
    }

    @ExceptionHandler(FunctionalValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleFunctionalValidation(
            final FunctionalValidationException ex, final HttpServletRequest request) {
        log.warn("Erreur de validation fonctionnelle [{}] path={} message={}",
                ex.getErrorCode(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.of(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        ex.getErrorCode(),
                        ex.getMessage(),
                        request.getRequestURI()
                ));
    }

    @ExceptionHandler(TechnicalException.class)
    public ResponseEntity<ApiErrorResponse> handleTechnical(
            final TechnicalException ex, final HttpServletRequest request) {
        log.error("Erreur technique [{}] path={} message={}",
                ex.getErrorCode(), request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.of(
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                        ErrorCode.INTERNAL_ERROR,
                        MSG_TECHNICAL_ERROR,
                        request.getRequestURI()
                ));
    }

    // -------------------------------------------------------------------------
    // Validation Spring (@Valid / ConstraintViolation)
    // -------------------------------------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(
            final MethodArgumentNotValidException ex, final HttpServletRequest request) {
        final List<ApiFieldError> fieldErrors = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(this::toApiFieldError)
                .toList();
        log.warn("Validation de requête échouée path={} champsEnErreur={}", request.getRequestURI(), fieldErrors.size());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.withDetails(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        ErrorCode.VALIDATION_ERROR,
                        MSG_INVALID_REQUEST,
                        request.getRequestURI(),
                        fieldErrors
                ));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            final ConstraintViolationException ex, final HttpServletRequest request) {
        final List<ApiFieldError> fieldErrors = ex.getConstraintViolations()
                .stream()
                .map(cv -> new ApiFieldError(
                        cv.getPropertyPath().toString(),
                        cv.getInvalidValue(),
                        cv.getMessage()
                ))
                .toList();
        log.warn("Violation de contrainte path={} violations={}", request.getRequestURI(), fieldErrors.size());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.withDetails(
                        HttpStatus.BAD_REQUEST.value(),
                        HttpStatus.BAD_REQUEST.getReasonPhrase(),
                        ErrorCode.VALIDATION_ERROR,
                        MSG_INVALID_REQUEST,
                        request.getRequestURI(),
                        fieldErrors
                ));
    }

    // -------------------------------------------------------------------------
    // Sécurité
    // -------------------------------------------------------------------------

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            final AccessDeniedException ex, final HttpServletRequest request) {
        log.warn("Accès refusé path={} message={}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of(
                        HttpStatus.FORBIDDEN.value(),
                        HttpStatus.FORBIDDEN.getReasonPhrase(),
                        ErrorCode.ACCESS_DENIED,
                        MSG_ACCESS_DENIED,
                        request.getRequestURI()
                ));
    }

    // -------------------------------------------------------------------------
    // Fallback — erreur technique inattendue
    // -------------------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            final Exception ex, final HttpServletRequest request) {
        log.error("Erreur inattendue path={} exception={}",
                request.getRequestURI(), ex.getClass().getName(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.of(
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                        ErrorCode.INTERNAL_ERROR,
                        MSG_TECHNICAL_ERROR,
                        request.getRequestURI()
                ));
    }

    // -------------------------------------------------------------------------
    // Utilitaires privés
    // -------------------------------------------------------------------------

    private ApiFieldError toApiFieldError(final FieldError fieldError) {
        return new ApiFieldError(
                fieldError.getField(),
                fieldError.getRejectedValue(),
                fieldError.getDefaultMessage()
        );
    }
}

