package com.azurcarpark.demo.integration.application.result;

import com.azurcarpark.demo.integration.application.model.MaintenanceRequestStatus;

import java.time.Instant;

/**
 * Résultat interne de la consultation du statut d'une demande d'intervention.
 *
 * <p>Ce record est renvoyé par {@code PartnerMaintenancePort.getMaintenanceRequestStatus()}
 * quel que soit le partenaire sous-jacent.
 *
 * @param partnerRequestId identifiant de la demande côté partenaire
 * @param status           statut courant (voir {@link MaintenanceRequestStatus})
 * @param updatedAt        horodatage de la dernière mise à jour du statut
 * @param technicianName   nom du technicien affecté ({@code null} si non encore affecté)
 * @param resolutionNotes  notes de résolution ({@code null} si la demande est en cours)
 */
public record MaintenanceRequestStatusResult(
        String partnerRequestId,
        MaintenanceRequestStatus status,
        Instant updatedAt,
        String technicianName,
        String resolutionNotes
) {
}

