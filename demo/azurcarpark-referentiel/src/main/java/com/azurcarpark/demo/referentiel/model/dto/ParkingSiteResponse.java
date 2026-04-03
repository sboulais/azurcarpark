package com.azurcarpark.demo.referentiel.model.dto;

import java.time.Instant;

/**
 * Représentation immuable d'un site de parking renvoyée dans les réponses API.
 *
 * <p>Expose {@code publicId} (UUID) et non l'identifiant technique interne.
 * Les champs d'audit ({@code createdAt}, {@code updatedAt}, {@code createdBy}, {@code updatedBy})
 * sont inclus pour permettre la traçabilité côté client.
 */
public record ParkingSiteResponse(
        String publicId,
        String code,
        String name,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {
}

