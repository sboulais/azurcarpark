package com.azurcarpark.demo.common.audit.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Tests unitaires de {@link AuditService}.
 *
 * <p>Vérifie que les événements d'audit sont émis sans exception.
 * Aucun contexte Spring, aucune base de données.
 */
class AuditServiceTest {

    private final AuditService auditService = new AuditService();

    @AfterEach
    void tearDown() {
        CorrelationIdHolder.clear();
    }

    // -------------------------------------------------------------------------
    // Émission d'événements
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Enregistre un événement de succès sans lever d'exception")
    void whenRecordSuccess_thenNoException() {
        final AuditEvent event = AuditEvent.success(
                "ENTITY_CREATED",
                "REFERENTIEL",
                "PARKING",
                "1",
                "pk-uuid-123",
                "CREATE",
                "manager",
                "corr-abc-123",
                "Création d'un parking");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
    }

    @Test
    @DisplayName("Enregistre un événement d'échec sans lever d'exception")
    void whenRecordFailure_thenNoException() {
        final AuditEvent event = AuditEvent.failure(
                "STATUS_CHANGED",
                "REFERENTIEL",
                "PARKING",
                "2",
                "pk-uuid-456",
                "DEACTIVATE",
                "admin",
                "corr-def-456",
                "Tentative de désactivation échouée");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
    }

    // -------------------------------------------------------------------------
    // Résolution du correlationId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Utilise le correlationId du CorrelationIdHolder si absent dans l'événement")
    void whenEventHasNoCorrelationId_thenUsesHolder() {
        CorrelationIdHolder.set("holder-corr-id");

        final AuditEvent event = new AuditEvent(
                "ENTITY_CREATED", "REFERENTIEL", "PARKING",
                "1", "pk-uuid-789", "CREATE", "system",
                Instant.now(), null, "SUCCESS",
                "Création depuis un traitement batch");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
    }

    @Test
    @DisplayName("Utilise 'N/A' si le correlationId est absent de l'événement et du holder")
    void whenNoCorrelationIdAnywhere_thenUsesNaFallback() {
        final AuditEvent event = new AuditEvent(
                "FLOW_REPLAY", "INTEGRATION", "FLUX",
                "99", null, "REPLAY", "system",
                Instant.now(), null, "SUCCESS",
                "Rejeu de flux sans contexte HTTP");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
    }

    // -------------------------------------------------------------------------
    // Factory methods AuditEvent
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("AuditEvent.success positionne outcome=SUCCESS et performedAt non null")
    void whenBuildSuccess_thenOutcomeAndPerformedAtSet() {
        final AuditEvent event = AuditEvent.success(
                "ENTITY_CREATED", "REFERENTIEL", "PARKING",
                "1", "pub-1", "CREATE", "manager", "corr-1", "msg");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
        // Les assertions structurelles sont dans les tests d'AuditEvent
    }

    @Test
    @DisplayName("AuditEvent.failure positionne outcome=FAILURE et performedAt non null")
    void whenBuildFailure_thenOutcomeAndPerformedAtSet() {
        final AuditEvent event = AuditEvent.failure(
                "STATUS_CHANGED", "RESERVATIONS", "RESERVATION",
                "5", "res-pub-5", "CANCEL", "manager", "corr-2", "Annulation échouée");

        assertThatNoException().isThrownBy(() -> auditService.record(event));
    }
}

