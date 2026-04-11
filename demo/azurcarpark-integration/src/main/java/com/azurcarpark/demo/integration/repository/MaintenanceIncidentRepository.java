package com.azurcarpark.demo.integration.repository;

import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.TransmissionStatus;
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
 *   <li>détection d'incidents ouverts sur un même équipement (prévention des doublons en P2.054) ;</li>
 *   <li>consultation par statut de transmission (rejeu des incidents non transmis en P2.054+).</li>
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
     * Recherche les incidents ouverts sur un équipement donné d'un site donné,
     * filtrés par statuts.
     *
     * <p>Usage principal : détecter un doublon actif avant de créer un nouvel incident
     * sur la même barrière (P2.054).
     *
     * @param parkingSiteCode code du site de parking
     * @param barrierCode     code de la barrière / équipement
     * @param statuses        ensemble de statuts à inclure (ex. {@code DECLARED}, {@code TRANSMITTED})
     * @return liste des incidents correspondant aux critères (peut être vide)
     */
    List<MaintenanceIncident> findByParkingSiteCodeAndBarrierCodeAndStatusIn(
            String parkingSiteCode,
            String barrierCode,
            Collection<MaintenanceIncidentStatus> statuses);

    /**
     * Recherche les incidents selon leur statut de transmission.
     *
     * <p>Usage principal : identifier les incidents en attente de transmission
     * ou dont la transmission a échoué (P2.054 — mécanisme de rejeu).
     *
     * @param transmissionStatus statut de transmission à filtrer
     * @return liste des incidents correspondants (peut être vide)
     */
    List<MaintenanceIncident> findByTransmissionStatus(TransmissionStatus transmissionStatus);
}

