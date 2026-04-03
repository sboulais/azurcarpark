package com.azurcarpark.demo.referentiel.controller;

import com.azurcarpark.demo.referentiel.model.dto.CreateParkingSiteRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingSiteResponse;
import com.azurcarpark.demo.referentiel.service.ParkingSiteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Contrôleur REST pour la gestion des sites de parking (P1.009).
 *
 * <p>Règles d'autorisation appliquées par {@code SecurityConfig} :
 * <ul>
 *   <li>{@code GET}  → {@code READONLY}, {@code MANAGER}, {@code ADMIN}</li>
 *   <li>{@code POST} → {@code MANAGER}, {@code ADMIN}</li>
 * </ul>
 *
 * <p>La désactivation est exposée via {@code POST /{publicId}/deactivate}
 * (sémantique métier explicite) plutôt que {@code DELETE} (suppression physique
 * non autorisée).
 */
@RestController
@RequestMapping("/api/v1/parking-sites")
public class ParkingSiteController {

    private final ParkingSiteService parkingSiteService;

    public ParkingSiteController(final ParkingSiteService parkingSiteService) {
        this.parkingSiteService = parkingSiteService;
    }

    /**
     * Crée un nouveau site de parking.
     *
     * @param request corps de la requête (validé)
     * @return {@code 201 Created} avec l'en-tête {@code Location} et le site créé
     */
    @PostMapping
    public ResponseEntity<ParkingSiteResponse> create(
            @Valid @RequestBody final CreateParkingSiteRequest request) {
        final ParkingSiteResponse response = parkingSiteService.create(request);
        final URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(response.publicId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Retourne un site de parking par son identifiant public.
     *
     * @param publicId UUID du site
     * @return {@code 200 OK} avec le site, ou {@code 404} si introuvable
     */
    @GetMapping("/{publicId}")
    public ResponseEntity<ParkingSiteResponse> findByPublicId(
            @PathVariable final String publicId) {
        return ResponseEntity.ok(parkingSiteService.findByPublicId(publicId));
    }

    /**
     * Désactive logiquement un site de parking.
     * La suppression physique n'est pas autorisée via cette API.
     *
     * @param publicId UUID du site à désactiver
     * @return {@code 204 No Content}, ou {@code 404} si le site est introuvable
     */
    @PostMapping("/{publicId}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable final String publicId) {
        parkingSiteService.deactivate(publicId);
        return ResponseEntity.noContent().build();
    }
}

