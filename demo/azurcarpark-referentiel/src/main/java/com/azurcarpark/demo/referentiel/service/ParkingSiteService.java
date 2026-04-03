package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.ParkingSite;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingSiteRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingSiteResponse;
import com.azurcarpark.demo.referentiel.repository.ParkingSiteRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service métier pour la gestion des sites de parking.
 *
 * <p>Cas d'usage couverts (P1.009) :
 * <ul>
 *   <li>Création d'un site avec contrôle d'unicité du code ;</li>
 *   <li>Consultation d'un site par son identifiant public ;</li>
 *   <li>Désactivation logique d'un site — la suppression physique est interdite.</li>
 * </ul>
 *
 * <p>Chaque opération de modification émet un événement d'audit fonctionnel
 * via {@link AuditService}.
 */
@Service
@Transactional
public class ParkingSiteService {

    private final ParkingSiteRepository parkingSiteRepository;
    private final AuditService auditService;

    public ParkingSiteService(final ParkingSiteRepository parkingSiteRepository,
                              final AuditService auditService) {
        this.parkingSiteRepository = parkingSiteRepository;
        this.auditService = auditService;
    }

    /**
     * Crée un nouveau site de parking.
     *
     * @param request données de création (validées par le contrôleur via {@code @Valid})
     * @return la représentation du site créé
     * @throws BusinessConflictException si un site avec ce code existe déjà
     */
    public ParkingSiteResponse create(final CreateParkingSiteRequest request) {
        if (parkingSiteRepository.existsByCode(request.code())) {
            throw new BusinessConflictException(
                    ErrorCode.PARKING_SITE_CODE_ALREADY_EXISTS,
                    "Un site avec le code « " + request.code() + " » existe déjà.");
        }

        final ParkingSite site = ParkingSite.create(
                UUID.randomUUID().toString(),
                request.code(),
                request.name()
        );
        final ParkingSite saved = parkingSiteRepository.save(site);

        auditService.record(AuditEvent.success(
                "ENTITY_CREATED", "REFERENTIEL", "PARKING_SITE",
                saved.getId().toString(), saved.getPublicId(),
                "CREATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Création du site « " + saved.getCode() + " »"));

        return ParkingSiteMapper.toResponse(saved);
    }

    /**
     * Retourne un site de parking par son identifiant public.
     *
     * @param publicId UUID du site
     * @return la représentation du site
     * @throws ResourceNotFoundException si aucun site ne correspond à ce publicId
     */
    @Transactional(readOnly = true)
    public ParkingSiteResponse findByPublicId(final String publicId) {
        return parkingSiteRepository.findByPublicId(publicId)
                .map(ParkingSiteMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PARKING_SITE_NOT_FOUND,
                        "Site de parking introuvable pour l'identifiant « " + publicId + " »."));
    }

    /**
     * Désactive logiquement un site de parking ({@code is_active = false}).
     * La suppression physique n'est pas autorisée.
     *
     * @param publicId UUID du site à désactiver
     * @throws ResourceNotFoundException si aucun site ne correspond à ce publicId
     */
    public void deactivate(final String publicId) {
        final ParkingSite site = parkingSiteRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PARKING_SITE_NOT_FOUND,
                        "Site de parking introuvable pour l'identifiant « " + publicId + " »."));

        site.setActive(false);
        parkingSiteRepository.save(site);

        auditService.record(AuditEvent.success(
                "STATUS_CHANGED", "REFERENTIEL", "PARKING_SITE",
                site.getId().toString(), publicId,
                "DEACTIVATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Désactivation du site « " + site.getCode() + " »"));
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

