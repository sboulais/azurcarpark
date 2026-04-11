package com.azurcarpark.demo.integration.repository;

import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link MaintenanceIncident}.
 *
 * <p>Opérations définies pour P2.053 :
 * <ul>
 *   <li>lecture par identifiant public ;</li>
 *   <li>existence par identifiant public ;</li>
 *   <li>détection d'incidents ouverts sur un même équipement (prévention des doublons en P2.054) ;</li>
 *   <li>lecture par couple prestataire / identifiant partenaire (réconciliation en P2.055) ;</li>
 *   <li>consultation par statut de synchronisation (rejeu des incidents non transmis en P2.054+).</li>
 * </ul>
 */
public interface MaintenanceIncidentRepository extends JpaRepository<MaintenanceIncident, Long> {

    /**
     * Recherche un incident par son identifiant public (UUID).
     *
     * @param publicId identifiant UUID exposé dans les APIs
     * @return l'incident correspondant, ou {@code Optional.empty()} si absent
     */
    Optional<MaintenanceIncident> findByPublicId(String publicId);

    /**
     * Vérifie l'existence d'un incident avec cet identifiant public.
     *
     * @param publicId identifiant UUID exposé dans les APIs
     * @return {@code true} si un incident avec ce {@code publicId} existe
     */
    boolean existsByPublicId(String publicId);

    /**
     * Recherche les incidents ouverts sur un équipement donné d'un site donné,
     * filtrés par statuts.
     *
     * <p>Usage principal : détecter un doublon actif avant de créer un nouvel incident
     * sur le même équipement (P2.054).
     *
     * @param parkingSiteCode code du site de parking
     * @param equipmentCode   code de l'équipement
     * @param statuses        ensemble de statuts à inclure (ex. {@code DECLARED}, {@code ACKNOWLEDGED})
     * @return liste des incidents correspondant aux critères (peut être vide)
     */
    List<MaintenanceIncident> findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
            String parkingSiteCode,
            String equipmentCode,
            Collection<MaintenanceIncidentStatus> statuses);

    /**
     * Recherche un incident par son couple prestataire / identifiant partenaire.
     *
     * <p>Usage principal : réconcilier la réponse partenaire avec l'incident interne (P2.055).
     *
     * @param partnerCode      code du prestataire (ex. {@code "AAM"})
     * @param partnerRequestId identifiant attribué par le partenaire
     * @return l'incident correspondant, ou {@code Optional.empty()} si absent
     */
    Optional<MaintenanceIncident> findByPartnerCodeAndPartnerRequestId(
            String partnerCode,
            String partnerRequestId);

    /**
     * Recherche les incidents selon leur statut de synchronisation partenaire.
     *
     * <p>Usage principal : identifier les incidents en attente ou dont la synchronisation
     * a échoué, en vue d'un rejeu (P2.054 — mécanisme de retry).
     *
     * @param partnerSyncStatus statut de synchronisation à filtrer
     * @return liste des incidents correspondants (peut être vide)
     */
    List<MaintenanceIncident> findByPartnerSyncStatus(PartnerSyncStatus partnerSyncStatus);
}
