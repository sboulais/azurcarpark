package com.azurcarpark.demo.referentiel.model;

import com.azurcarpark.demo.common.audit.model.AuditableEntity;
import jakarta.persistence.*;

/**
 * Entité JPA représentant un site de parking de la métropole de Nice.
 *
 * <p>Un site de parking est une entité métier de référentiel distincte du
 * parking logique/global. Il identifie un emplacement physique.
 *
 * <p>Étend {@link AuditableEntity} pour les quatre colonnes d'audit
 * ({@code created_at}, {@code updated_at}, {@code created_by}, {@code updated_by}).
 *
 * <p>L'identifiant technique {@code id} est réservé à l'usage interne ;
 * seul {@code publicId} (UUID CHAR(36)) est exposé dans les APIs.
 *
 * <p>Règles métier :
 * <ul>
 *   <li>{@code code} est unique dans tout le référentiel.</li>
 *   <li>La suppression physique n'est pas autorisée — la désactivation
 *       logique passe par {@link #setActive(boolean)}.</li>
 * </ul>
 */
@Entity
@Table(name = "parking_site")
public class ParkingSite extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, length = 36)
    private String publicId;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /**
     * Constructeur réservé à JPA — ne pas utiliser directement.
     * Utiliser la factory method {@link #create(String, String, String)}.
     */
    protected ParkingSite() {
        // constructeur JPA
    }

    /**
     * Factory method — crée un nouveau site de parking actif.
     *
     * @param publicId identifiant public UUID v4 (généré par le service appelant)
     * @param code     code métier unique du site
     * @param name     libellé du site
     * @return une nouvelle instance de {@code ParkingSite}, non encore persistée
     */
    public static ParkingSite create(final String publicId, final String code, final String name) {
        final ParkingSite site = new ParkingSite();
        site.publicId = publicId;
        site.code = code;
        site.name = name;
        site.active = true;
        return site;
    }

    // --- Getters ---

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }

    // --- Setters (usage restreint au service) ---

    public void setCode(final String code) {
        this.code = code;
    }

    public void setName(final String name) {
        this.name = name;
    }

    /**
     * Désactive logiquement le site de parking.
     * La suppression physique n'est pas autorisée via l'API publique.
     *
     * @param active {@code false} pour désactiver le site
     */
    public void setActive(final boolean active) {
        this.active = active;
    }
}

