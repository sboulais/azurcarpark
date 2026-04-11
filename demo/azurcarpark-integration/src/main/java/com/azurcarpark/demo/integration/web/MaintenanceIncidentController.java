package com.azurcarpark.demo.integration.web;

import com.azurcarpark.demo.integration.service.MaintenanceIncidentDeclarationService;
import com.azurcarpark.demo.integration.web.dto.DeclareMaintenanceIncidentRequest;
import com.azurcarpark.demo.integration.web.dto.MaintenanceIncidentResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Contrôleur REST pour la déclaration d'incidents d'équipement (P2.054).
 *
 * <p>Règles d'autorisation appliquées globalement par {@code SecurityConfig} :
 * <ul>
 *   <li>{@code POST /api/**} → {@code MANAGER}, {@code ADMIN}</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/maintenance-incidents")
public class MaintenanceIncidentController {

    private final MaintenanceIncidentDeclarationService declarationService;

    public MaintenanceIncidentController(
            final MaintenanceIncidentDeclarationService declarationService) {
        this.declarationService = declarationService;
    }

    /**
     * Déclare un nouvel incident d'équipement et déclenche la transmission initiale
     * au prestataire de maintenance.
     *
     * <p>Même en cas d'échec de transmission partenaire, l'incident est créé et conservé
     * ({@code partnerSyncStatus = FAILED}). Le client reçoit toujours {@code 201 Created}.
     *
     * @param request corps de la requête (validé)
     * @return {@code 201 Created} avec l'en-tête {@code Location} et l'incident créé
     */
    @PostMapping
    public ResponseEntity<MaintenanceIncidentResponse> declare(
            @Valid @RequestBody final DeclareMaintenanceIncidentRequest request) {
        final MaintenanceIncidentResponse response = declarationService.declare(request);
        final URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(response.publicId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }
}

