package com.azurcarpark.demo.referentiel.controller;

import com.azurcarpark.demo.referentiel.model.dto.CreateParkingRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingResponse;
import com.azurcarpark.demo.referentiel.model.dto.UpdateParkingRequest;
import com.azurcarpark.demo.referentiel.service.ParkingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Contrôleur REST pour la gestion des parkings.
 *
 * <p>Règles d'autorisation appliquées par {@code SecurityConfig} :
 * <ul>
 *   <li>{@code GET}    → {@code READONLY}, {@code MANAGER}, {@code ADMIN}</li>
 *   <li>{@code POST}   → {@code MANAGER}, {@code ADMIN}</li>
 *   <li>{@code PUT}    → {@code MANAGER}, {@code ADMIN}</li>
 *   <li>{@code DELETE} → {@code ADMIN}</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/parkings")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(final ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    /**
     * Crée un nouveau parking.
     *
     * @param request corps de la requête (validé)
     * @return {@code 201 Created} avec l'en-tête {@code Location} et le parking créé
     */
    @PostMapping
    public ResponseEntity<ParkingResponse> create(@Valid @RequestBody final CreateParkingRequest request) {
        final ParkingResponse response = parkingService.create(request);
        final URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{publicId}")
                .buildAndExpand(response.publicId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Retourne la liste paginée des parkings.
     *
     * @param pageable paramètres de pagination (défaut : 20 éléments, tri par {@code code})
     * @return {@code 200 OK} avec la page de parkings
     */
    @GetMapping
    public ResponseEntity<Page<ParkingResponse>> findAll(
            @PageableDefault(size = 20, sort = "code") final Pageable pageable) {
        return ResponseEntity.ok(parkingService.findAll(pageable));
    }

    /**
     * Retourne un parking par son identifiant public.
     *
     * @param publicId UUID du parking
     * @return {@code 200 OK} avec le parking, ou {@code 404} si introuvable
     */
    @GetMapping("/{publicId}")
    public ResponseEntity<ParkingResponse> findByPublicId(@PathVariable final String publicId) {
        return ResponseEntity.ok(parkingService.findByPublicId(publicId));
    }

    /**
     * Met à jour un parking existant.
     *
     * @param publicId UUID du parking à modifier
     * @param request  corps de la requête (validé)
     * @return {@code 200 OK} avec le parking mis à jour, ou {@code 404}/{@code 409}
     */
    @PutMapping("/{publicId}")
    public ResponseEntity<ParkingResponse> update(
            @PathVariable final String publicId,
            @Valid @RequestBody final UpdateParkingRequest request) {
        return ResponseEntity.ok(parkingService.update(publicId, request));
    }

    /**
     * Désactive logiquement un parking (suppression logique).
     *
     * @param publicId UUID du parking à désactiver
     * @return {@code 204 No Content}, ou {@code 404} si introuvable
     */
    @DeleteMapping("/{publicId}")
    public ResponseEntity<Void> deactivate(@PathVariable final String publicId) {
        parkingService.deactivate(publicId);
        return ResponseEntity.noContent().build();
    }
}

