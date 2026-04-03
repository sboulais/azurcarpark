package com.azurcarpark.demo.referentiel.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de requête pour la création d'un site de parking.
 *
 * <p>{@code code} et {@code name} sont obligatoires.
 * Le {@code publicId} est généré par le service ; le statut actif est positionné
 * à {@code true} par défaut à la création.
 */
public record CreateParkingSiteRequest(

        @NotBlank(message = "Le code est obligatoire.")
        @Size(max = 50, message = "Le code ne peut pas dépasser 50 caractères.")
        String code,

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 150, message = "Le nom ne peut pas dépasser 150 caractères.")
        String name
) {
}

