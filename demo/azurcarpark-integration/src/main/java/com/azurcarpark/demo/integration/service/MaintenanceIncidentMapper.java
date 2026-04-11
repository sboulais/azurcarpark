package com.azurcarpark.demo.integration.service;

import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.web.dto.MaintenanceIncidentResponse;

/**
 * Utilitaire de conversion entre l'entité {@link MaintenanceIncident}
 * et le DTO {@link MaintenanceIncidentResponse}.
 */
final class MaintenanceIncidentMapper {

    private MaintenanceIncidentMapper() {
        // classe utilitaire — pas d'instanciation
    }

    static MaintenanceIncidentResponse toResponse(final MaintenanceIncident incident) {
        return new MaintenanceIncidentResponse(
                incident.getPublicId(),
                incident.getParkingSitePublicId(),
                incident.getParkingSiteCode(),
                incident.getEquipmentCode(),
                incident.getIncidentType(),
                incident.getSeverity(),
                incident.getIncidentStatus(),
                incident.getDescription(),
                incident.getDeclaredBy(),
                incident.getDeclaredAt(),
                incident.getPartnerCode(),
                incident.getPartnerSyncStatus(),
                incident.getPartnerRequestId(),
                incident.getLastPartnerSyncAt(),
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getCreatedBy(),
                incident.getUpdatedBy()
        );
    }
}

