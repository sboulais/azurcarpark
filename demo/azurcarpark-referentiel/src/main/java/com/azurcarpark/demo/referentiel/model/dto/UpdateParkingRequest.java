package com.azurcarpark.demo.referentiel.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de requête pour la mise à jour d'un parking existant.
 *
 * <p>Le statut d'activation ({@code isActive}) n'est pas modifiable via cette requête ;
 * la désactivation logique se fait via {@code DELETE /api/v1/parkings/{publicId}}.
 */
public record UpdateParkingRequest(

        @NotBlank(message = "Le code est obligatoire.")
        @Size(max = 50, message = "Le code ne peut pas dépasser 50 caractères.")
        String code,

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 150, message = "Le nom ne peut pas dépasser 150 caractères.")
        String name,

        @Size(max = 500, message = "La description ne peut pas dépasser 500 caractères.")
        String description,

        @Size(max = 255, message = "L'adresse (ligne 1) ne peut pas dépasser 255 caractères.")
        String addressLine1,

        @Size(max = 255, message = "L'adresse (ligne 2) ne peut pas dépasser 255 caractères.")
        String addressLine2,

        @Size(max = 20, message = "Le code postal ne peut pas dépasser 20 caractères.")
        String postalCode,

        @Size(max = 100, message = "La ville ne peut pas dépasser 100 caractères.")
        String city,

        @Size(min = 2, max = 2, message = "Le code pays doit comporter exactement 2 caractères.")
        String countryCode,

        @Size(max = 50, message = "Le fuseau horaire ne peut pas dépasser 50 caractères.")
        String timezone
) {
}

