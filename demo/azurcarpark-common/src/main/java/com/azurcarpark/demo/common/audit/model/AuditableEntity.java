package com.azurcarpark.demo.common.audit.model;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

/**
 * Classe de base JPA pour les entités auditées d'AzurCarPark.
 *
 * <p>Fournit les quatre champs d'audit communs, alimentés automatiquement
 * par Spring Data JPA Auditing (voir {@link com.azurcarpark.demo.common.audit.config.JpaAuditingConfig}) :
 * <ul>
 *   <li>{@code created_at}  — instant de création de l'enregistrement ;</li>
 *   <li>{@code updated_at}  — instant de dernière modification ;</li>
 *   <li>{@code created_by}  — identifiant de l'utilisateur ayant créé l'entité ;</li>
 *   <li>{@code updated_by}  — identifiant de l'utilisateur ayant modifié l'entité en dernier.</li>
 * </ul>
 *
 * <p>Toute entité critique doit étendre cette classe et posséder les colonnes
 * correspondantes dans le schéma SQL (migration Flyway requise).
 *
 * <p>Convention de nommage SQL : {@code created_at}, {@code updated_at},
 * {@code created_by}, {@code updated_by}.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false, length = 100)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 100)
    private String updatedBy;

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}

