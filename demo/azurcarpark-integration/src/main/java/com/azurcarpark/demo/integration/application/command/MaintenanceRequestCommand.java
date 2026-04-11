package com.azurcarpark.demo.integration.application.command;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;

import java.time.Instant;

/**
 * Commande interne représentant une demande d'intervention de maintenance.
 *
 * <p>Ce record est le modèle interne de l'application ; il ne dépend
 * pas du contrat SOAP d'un partenaire spécifique. Tout nouveau partenaire
 * de maintenance consomme ce même type de commande.
 *
 * @param parkingSiteCode code du site de parking concerné
 * @param barrierCode     code de la barrière en panne
 * @param incidentType    type d'incident (voir {@link MaintenanceIncidentType})
 * @param severity        niveau de criticité (voir {@link MaintenanceSeverity})
 * @param description     description optionnelle de l'incident (peut être {@code null})
 * @param reportedAt      horodatage de signalement (UTC recommandé)
 */
public record MaintenanceRequestCommand(
        String parkingSiteCode,
        String barrierCode,
        MaintenanceIncidentType incidentType,
        MaintenanceSeverity severity,
        String description,
        Instant reportedAt
) {
}

