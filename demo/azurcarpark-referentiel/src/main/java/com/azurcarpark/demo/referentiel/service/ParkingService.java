package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.Parking;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingResponse;
import com.azurcarpark.demo.referentiel.model.dto.UpdateParkingRequest;
import com.azurcarpark.demo.referentiel.repository.ParkingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service métier pour la gestion des parkings.
 *
 * <p>Chaque opération de modification émet un événement d'audit fonctionnel
 * via {@link AuditService} (voir conventions dans AGENTS.md).
 */
@Service
@Transactional
public class ParkingService {

    private final ParkingRepository parkingRepository;
    private final AuditService auditService;

    public ParkingService(final ParkingRepository parkingRepository,
                          final AuditService auditService) {
        this.parkingRepository = parkingRepository;
        this.auditService = auditService;
    }

    /**
     * Crée un nouveau parking.
     *
     * @param request données de création (validées par le contrôleur via {@code @Valid})
     * @return la représentation du parking créé
     * @throws BusinessConflictException si un parking avec ce code existe déjà
     */
    public ParkingResponse create(final CreateParkingRequest request) {
        if (parkingRepository.existsByCode(request.code())) {
            throw new BusinessConflictException(
                    ErrorCode.PARKING_CODE_ALREADY_EXISTS,
                    "Un parking avec le code « " + request.code() + " » existe déjà.");
        }

        final Parking parking = Parking.create(
                UUID.randomUUID().toString(),
                request.code(),
                request.name(),
                request.description(),
                request.addressLine1(),
                request.addressLine2(),
                request.postalCode(),
                request.city(),
                request.countryCode(),
                request.timezone()
        );
        final Parking saved = parkingRepository.save(parking);

        auditService.record(AuditEvent.success(
                "ENTITY_CREATED", "REFERENTIEL", "PARKING",
                saved.getId().toString(), saved.getPublicId(),
                "CREATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Création du parking « " + saved.getCode() + " »"));

        return ParkingMapper.toResponse(saved);
    }

    /**
     * Retourne la liste paginée de tous les parkings.
     *
     * @param pageable paramètres de pagination et de tri
     * @return page de réponses parking
     */
    @Transactional(readOnly = true)
    public Page<ParkingResponse> findAll(final Pageable pageable) {
        return parkingRepository.findAll(pageable).map(ParkingMapper::toResponse);
    }

    /**
     * Retourne un parking par son identifiant public.
     *
     * @param publicId UUID du parking
     * @return la représentation du parking
     * @throws ResourceNotFoundException si aucun parking ne correspond à ce publicId
     */
    @Transactional(readOnly = true)
    public ParkingResponse findByPublicId(final String publicId) {
        return parkingRepository.findByPublicId(publicId)
                .map(ParkingMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PARKING_NOT_FOUND,
                        "Parking introuvable pour l'identifiant « " + publicId + " »."));
    }

    /**
     * Met à jour les informations d'un parking existant.
     *
     * @param publicId UUID du parking à modifier
     * @param request  nouvelles données (validées par le contrôleur via {@code @Valid})
     * @return la représentation du parking mis à jour
     * @throws ResourceNotFoundException si aucun parking ne correspond à ce publicId
     * @throws BusinessConflictException si le nouveau code est déjà utilisé par un autre parking
     */
    public ParkingResponse update(final String publicId, final UpdateParkingRequest request) {
        final Parking parking = parkingRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PARKING_NOT_FOUND,
                        "Parking introuvable pour l'identifiant « " + publicId + " »."));

        if (!parking.getCode().equals(request.code())
                && parkingRepository.existsByCodeAndPublicIdNot(request.code(), publicId)) {
            throw new BusinessConflictException(
                    ErrorCode.PARKING_CODE_ALREADY_EXISTS,
                    "Un parking avec le code « " + request.code() + " » existe déjà.");
        }

        parking.setCode(request.code());
        parking.setName(request.name());
        parking.setDescription(request.description());
        parking.setAddressLine1(request.addressLine1());
        parking.setAddressLine2(request.addressLine2());
        parking.setPostalCode(request.postalCode());
        parking.setCity(request.city());
        if (request.countryCode() != null && !request.countryCode().isBlank()) {
            parking.setCountryCode(request.countryCode());
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            parking.setTimezone(request.timezone());
        }

        final Parking saved = parkingRepository.save(parking);

        auditService.record(AuditEvent.success(
                "ENTITY_UPDATED", "REFERENTIEL", "PARKING",
                saved.getId().toString(), saved.getPublicId(),
                "UPDATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Mise à jour du parking « " + saved.getCode() + " »"));

        return ParkingMapper.toResponse(saved);
    }

    /**
     * Désactive logiquement un parking (suppression logique — {@code is_active = false}).
     * Opération irréversible via l'API publique.
     *
     * @param publicId UUID du parking à désactiver
     * @throws ResourceNotFoundException si aucun parking ne correspond à ce publicId
     */
    public void deactivate(final String publicId) {
        final Parking parking = parkingRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PARKING_NOT_FOUND,
                        "Parking introuvable pour l'identifiant « " + publicId + " »."));

        parking.setActive(false);
        parkingRepository.save(parking);

        auditService.record(AuditEvent.success(
                "STATUS_CHANGED", "REFERENTIEL", "PARKING",
                parking.getId().toString(), publicId,
                "DEACTIVATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Désactivation du parking « " + parking.getCode() + " »"));
    }

    // -------------------------------------------------------------------------
    // Utilitaires privés
    // -------------------------------------------------------------------------

    /**
     * Résout l'utilisateur courant depuis le contexte de sécurité Spring Security.
     * Conforme à la logique de {@link com.azurcarpark.demo.common.audit.support.AuditorAwareImpl}.
     */
    private String resolveCurrentUser() {
        final Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            return authentication.getName();
        }
        return "system";
    }
}

