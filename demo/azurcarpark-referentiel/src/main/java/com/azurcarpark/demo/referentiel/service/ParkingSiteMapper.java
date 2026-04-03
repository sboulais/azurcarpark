package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.referentiel.model.ParkingSite;
import com.azurcarpark.demo.referentiel.model.dto.ParkingSiteResponse;

/**
 * Utilitaire de conversion entre l'entité {@link ParkingSite} et le DTO {@link ParkingSiteResponse}.
 */
final class ParkingSiteMapper {

    private ParkingSiteMapper() {
        // classe utilitaire — pas d'instanciation
    }

    static ParkingSiteResponse toResponse(final ParkingSite site) {
        return new ParkingSiteResponse(
                site.getPublicId(),
                site.getCode(),
                site.getName(),
                site.isActive(),
                site.getCreatedAt(),
                site.getUpdatedAt(),
                site.getCreatedBy(),
                site.getUpdatedBy()
        );
    }
}

