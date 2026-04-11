package com.azurcarpark.demo.integration.web.dto;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corps de requête pour la déclaration d'un incident d'équipement (P2.054).
 *
 * <p>Le déclarant ({@code declaredBy}) n'est pas fourni par le client :
 * il est résolu depuis le contexte de sécurité Spring Security par le service.
 * Le {@code publicId} est généré par le service ; le statut initial est toujours
 * {@link com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus#DECLARED}.
 */
public record DeclareMaintenanceIncidentRequest(

        @NotBlank(message = "L'identifiant public du site de parking est obligatoire.")
        @Size(max = 36, message = "L'identifiant public du site ne peut pas dépasser 36 caractères.")
        String parkingSitePublicId,

        @NotBlank(message = "Le code du site de parking est obligatoire.")
        @Size(max = 50, message = "Le code du site ne peut pas dépasser 50 caractères.")
        String parkingSiteCode,

        @NotBlank(message = "Le code de l'équipement est obligatoire.")
        @Size(max = 100, message = "Le code de l'équipement ne peut pas dépasser 100 caractères.")
        String equipmentCode,

        @NotNull(message = "Le type d'incident est obligatoire.")
        MaintenanceIncidentType incidentType,

        @NotNull(message = "Le niveau de criticité est obligatoire.")
        MaintenanceSeverity severity,

        @Size(max = 500, message = "La description ne peut pas dépasser 500 caractères.")
        String description
) {
}

