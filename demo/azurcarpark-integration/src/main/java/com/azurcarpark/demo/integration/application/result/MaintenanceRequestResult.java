package com.azurcarpark.demo.integration.application.result;

import com.azurcarpark.demo.integration.application.model.MaintenanceRequestStatus;

import java.time.Instant;

/**
 * Résultat interne de la création d'une demande d'intervention.
 *
 * <p>Ce record est renvoyé par {@code PartnerMaintenancePort.createMaintenanceRequest()}
 * quel que soit le partenaire sous-jacent.
 *
 * @param partnerRequestId    identifiant de la demande attribué par le partenaire
 * @param status              statut initial retourné par le partenaire
 *                            (voir {@link MaintenanceRequestStatus})
 * @param estimatedResponseAt date/heure estimée de première réponse du partenaire
 *                            ({@code null} si non fournie)
 */
public record MaintenanceRequestResult(
        String partnerRequestId,
        MaintenanceRequestStatus status,
        Instant estimatedResponseAt
) {
}

