package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.referentiel.model.Parking;
import com.azurcarpark.demo.referentiel.model.dto.ParkingResponse;

/**
 * Utilitaire de conversion entre l'entité {@link Parking} et le DTO {@link ParkingResponse}.
 */
final class ParkingMapper {

    private ParkingMapper() {
        // classe utilitaire — pas d'instanciation
    }

    static ParkingResponse toResponse(final Parking parking) {
        return new ParkingResponse(
                parking.getPublicId(),
                parking.getCode(),
                parking.getName(),
                parking.getDescription(),
                parking.getAddressLine1(),
                parking.getAddressLine2(),
                parking.getPostalCode(),
                parking.getCity(),
                parking.getCountryCode(),
                parking.getTimezone(),
                parking.isActive(),
                parking.getCreatedAt(),
                parking.getUpdatedAt(),
                parking.getCreatedBy(),
                parking.getUpdatedBy()
        );
    }
}

