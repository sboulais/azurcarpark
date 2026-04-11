package com.azurcarpark.demo.integration.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import com.azurcarpark.demo.integration.api.PartnerMaintenancePort;
import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;
import com.azurcarpark.demo.integration.repository.MaintenanceIncidentRepository;
import com.azurcarpark.demo.integration.web.dto.DeclareMaintenanceIncidentRequest;
import com.azurcarpark.demo.integration.web.dto.MaintenanceIncidentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service applicatif de déclaration d'incident d'équipement (P2.054).
 *
 * <p>Cas d'usage couvert :
 * <ul>
 *   <li>Validation de la demande : détection d'un doublon ouvert sur le même équipement.</li>
 *   <li>Persistance locale de l'incident avec statut initial {@code DECLARED} / {@code NOT_SENT}.</li>
 *   <li>Affectation du prestataire cible via {@link PartnerAssignmentPolicy}.</li>
 *   <li>Transmission de la demande initiale via {@link PartnerMaintenancePort}.</li>
 *   <li>Mise à jour de l'état de synchronisation : {@code SENT} ou {@code FAILED}.</li>
 * </ul>
 *
 * <p><strong>Règle de traçabilité</strong> : un échec de transmission partenaire ne supprime
 * jamais l'incident — {@code partnerSyncStatus = FAILED} le matérialise pour un rejeu ultérieur.
 */
@Service
@Transactional
public class MaintenanceIncidentDeclarationService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceIncidentDeclarationService.class);

    /** Statuts considérés comme « ouverts » pour la détection de doublons. */
    private static final List<MaintenanceIncidentStatus> OPEN_STATUSES = List.of(
            MaintenanceIncidentStatus.DECLARED,
            MaintenanceIncidentStatus.ACKNOWLEDGED,
            MaintenanceIncidentStatus.IN_PROGRESS
    );

    private final MaintenanceIncidentRepository repository;
    private final PartnerMaintenancePort partnerPort;
    private final PartnerAssignmentPolicy assignmentPolicy;
    private final AuditService auditService;

    public MaintenanceIncidentDeclarationService(
            final MaintenanceIncidentRepository repository,
            final PartnerMaintenancePort partnerPort,
            final PartnerAssignmentPolicy assignmentPolicy,
            final AuditService auditService) {
        this.repository = repository;
        this.partnerPort = partnerPort;
        this.assignmentPolicy = assignmentPolicy;
        this.auditService = auditService;
    }

    /**
     * Déclare un nouvel incident d'équipement et tente sa transmission initiale au prestataire.
     *
     * @param request données de la déclaration (validées par le contrôleur via {@code @Valid})
     * @return la représentation de l'incident créé (incluant le statut de synchronisation)
     * @throws BusinessConflictException si un incident ouvert existe déjà sur ce même équipement
     */
    public MaintenanceIncidentResponse declare(final DeclareMaintenanceIncidentRequest request) {

        // 1. Détection d'un doublon ouvert
        final List<MaintenanceIncident> openIncidents = repository
                .findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                        request.parkingSiteCode(),
                        request.equipmentCode(),
                        OPEN_STATUSES);

        if (!openIncidents.isEmpty()) {
            throw new BusinessConflictException(
                    ErrorCode.MAINTENANCE_INCIDENT_DUPLICATE_OPEN,
                    "Un incident ouvert existe déjà pour l'équipement « "
                            + request.equipmentCode() + " » sur le site « "
                            + request.parkingSiteCode() + " ».");
        }

        // 2. Affectation du prestataire cible
        final String partnerCode = assignmentPolicy.assignPartner(
                request.parkingSiteCode(), request.equipmentCode());

        // 3. Création et première persistance de l'incident
        final Instant now = Instant.now();
        final MaintenanceIncident incident = MaintenanceIncident.create(
                UUID.randomUUID().toString(),
                request.parkingSitePublicId(),
                request.parkingSiteCode(),
                request.equipmentCode(),
                request.incidentType(),
                request.severity(),
                request.description(),
                resolveCurrentUser(),
                now
        );
        incident.setPartnerCode(partnerCode);
        MaintenanceIncident saved = repository.save(incident);

        // 4. Audit de création
        auditService.record(AuditEvent.success(
                "ENTITY_CREATED", "INTEGRATION", "MAINTENANCE_INCIDENT",
                saved.getId().toString(), saved.getPublicId(),
                "CREATE", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Déclaration de l'incident sur l'équipement « " + saved.getEquipmentCode() + " »"));

        // 5. Transmission au partenaire (l'incident est déjà persisté — un échec ne l'efface pas)
        saved = transmitToPartner(saved);

        return MaintenanceIncidentMapper.toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Transmission partenaire
    // -------------------------------------------------------------------------

    /**
     * Tente la transmission de l'incident au prestataire de maintenance.
     *
     * <p>En cas d'échec ({@link PartnerMaintenanceFault} ou {@link TechnicalException}),
     * l'incident est mis à jour avec {@link PartnerSyncStatus#FAILED} et conservé
     * (pas de propagation de l'exception — l'incident reste traçable pour un rejeu).
     *
     * @param incident l'incident déjà persisté
     * @return l'incident mis à jour après tentative de transmission
     */
    private MaintenanceIncident transmitToPartner(final MaintenanceIncident incident) {
        final MaintenanceRequestCommand command = new MaintenanceRequestCommand(
                incident.getParkingSiteCode(),
                incident.getEquipmentCode(),
                incident.getIncidentType(),
                incident.getSeverity(),
                incident.getDescription(),
                incident.getDeclaredAt()
        );

        try {
            final MaintenanceRequestResult result = partnerPort.createMaintenanceRequest(command);
            incident.setPartnerSyncStatus(PartnerSyncStatus.SENT);
            incident.setPartnerRequestId(result.partnerRequestId());
            incident.setLastPartnerSyncAt(Instant.now());
            final MaintenanceIncident updated = repository.save(incident);

            auditService.record(AuditEvent.success(
                    "PARTNER_SYNC", "INTEGRATION", "MAINTENANCE_INCIDENT",
                    updated.getId().toString(), updated.getPublicId(),
                    "TRANSMIT", resolveCurrentUser(), CorrelationIdHolder.get(),
                    "Transmission réussie au prestataire « " + updated.getPartnerCode()
                            + " » — référence partenaire : " + result.partnerRequestId()));

            return updated;

        } catch (final PartnerMaintenanceFault fault) {
            log.warn("Fault partenaire lors de la transmission de l'incident {} : [{}] {}",
                    incident.getPublicId(), fault.faultCode(), fault.faultMessage());
            return markTransmissionFailed(incident, fault.faultMessage());

        } catch (final TechnicalException ex) {
            log.warn("Erreur technique lors de la transmission de l'incident {} : {}",
                    incident.getPublicId(), ex.getMessage());
            return markTransmissionFailed(incident, ex.getMessage());
        }
    }

    /**
     * Marque l'incident comme non transmis ({@link PartnerSyncStatus#FAILED})
     * et émet un événement d'audit de type FAILURE.
     */
    private MaintenanceIncident markTransmissionFailed(
            final MaintenanceIncident incident, final String reason) {
        incident.setPartnerSyncStatus(PartnerSyncStatus.FAILED);
        incident.setLastPartnerSyncAt(Instant.now());
        final MaintenanceIncident updated = repository.save(incident);

        auditService.record(AuditEvent.failure(
                "PARTNER_SYNC", "INTEGRATION", "MAINTENANCE_INCIDENT",
                updated.getId().toString(), updated.getPublicId(),
                "TRANSMIT", resolveCurrentUser(), CorrelationIdHolder.get(),
                "Échec de transmission au prestataire « " + updated.getPartnerCode()
                        + " » : " + reason));

        return updated;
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

