package com.azurcarpark.demo.referentiel.repository;

import com.azurcarpark.demo.referentiel.model.Parking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository Spring Data JPA pour l'entité {@link Parking}.
 */
public interface ParkingRepository extends JpaRepository<Parking, Long> {

    /**
     * Recherche un parking par son identifiant public (UUID).
     *
     * @param publicId identifiant UUID exposé dans les APIs
     * @return le parking correspondant, ou {@code Optional.empty()} si absent
     */
    Optional<Parking> findByPublicId(String publicId);

    /**
     * Vérifie l'existence d'un parking avec ce code (pour détecter les doublons à la création).
     *
     * @param code code unique du parking
     * @return {@code true} si un parking avec ce code existe déjà
     */
    boolean existsByCode(String code);

    /**
     * Vérifie l'existence d'un parking avec ce code, en excluant celui identifié par {@code publicId}
     * (pour détecter les doublons lors d'une mise à jour).
     *
     * @param code     code unique à vérifier
     * @param publicId publicId du parking en cours de mise à jour (exclu du contrôle)
     * @return {@code true} si un autre parking possède déjà ce code
     */
    boolean existsByCodeAndPublicIdNot(String code, String publicId);
}

