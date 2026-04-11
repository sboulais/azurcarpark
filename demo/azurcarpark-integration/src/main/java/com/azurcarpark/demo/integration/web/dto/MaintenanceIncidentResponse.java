package com.azurcarpark.demo.integration.web.dto;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;

import java.time.Instant;

/**
 * Représentation immuable d'un incident d'équipement renvoyée dans les réponses API (P2.054).
 *
 * <p>Expose {@code publicId} (UUID) et non l'identifiant technique interne.
 * Les champs d'audit ({@code createdAt}, {@code updatedAt}, {@code createdBy}, {@code updatedBy})
 * sont inclus pour la traçabilité côté client.
 *
 * <p>Le champ {@code partnerSyncStatus} permet au client de comprendre immédiatement
 * si l'incident a déjà été transmis au prestataire et si une référence partenaire est disponible.
 */
public record MaintenanceIncidentResponse(
        String publicId,
        String parkingSitePublicId,
        String parkingSiteCode,
        String equipmentCode,
        MaintenanceIncidentType incidentType,
        MaintenanceSeverity severity,
        MaintenanceIncidentStatus incidentStatus,
        String description,
        String declaredBy,
        Instant declaredAt,
        String partnerCode,
        PartnerSyncStatus partnerSyncStatus,
        String partnerRequestId,
        Instant lastPartnerSyncAt,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {
}

