package com.azurcarpark.demo.referentiel.repository;

import com.azurcarpark.demo.referentiel.model.ParkingSite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link ParkingSite}.
 *
 * <p>Opérations minimales attendues par P1.008 :
 * <ul>
 *   <li>sauvegarde d'un site (via {@link #save}) ;</li>
 *   <li>lecture par identifiant public ;</li>
 *   <li>lecture par code ;</li>
 *   <li>test d'existence par code (contrôle d'unicité à la création) ;</li>
 *   <li>test d'existence par code en excluant un site donné (contrôle à la mise à jour).</li>
 * </ul>
 */
public interface ParkingSiteRepository extends JpaRepository<ParkingSite, Long> {

    /**
     * Recherche un site de parking par son identifiant public (UUID).
     *
     * @param publicId identifiant UUID exposé dans les APIs
     * @return le site correspondant, ou {@code Optional.empty()} si absent
     */
    Optional<ParkingSite> findByPublicId(String publicId);

    /**
     * Recherche un site de parking par son code métier.
     *
     * @param code code unique du site
     * @return le site correspondant, ou {@code Optional.empty()} si absent
     */
    Optional<ParkingSite> findByCode(String code);

    /**
     * Vérifie l'existence d'un site avec ce code (pour détecter les doublons à la création).
     *
     * @param code code unique du site
     * @return {@code true} si un site avec ce code existe déjà
     */
    boolean existsByCode(String code);

    /**
     * Vérifie l'existence d'un site avec ce code, en excluant celui identifié par {@code publicId}
     * (pour détecter les doublons lors d'une mise à jour).
     *
     * @param code     code unique à vérifier
     * @param publicId publicId du site en cours de mise à jour (exclu du contrôle)
     * @return {@code true} si un autre site possède déjà ce code
     */
    boolean existsByCodeAndPublicIdNot(String code, String publicId);
}

