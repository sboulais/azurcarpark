package com.azurcarpark.demo.referentiel.model;

import com.azurcarpark.demo.common.audit.model.AuditableEntity;
import jakarta.persistence.*;

/**
 * Entité JPA représentant un parking de la métropole de Nice.
 *
 * <p>Étend {@link AuditableEntity} pour les quatre colonnes d'audit
 * ({@code created_at}, {@code updated_at}, {@code created_by}, {@code updated_by}).
 *
 * <p>L'identifiant technique {@code id} est réservé à l'usage interne ;
 * seul {@code publicId} (UUID CHAR(36)) est exposé dans les APIs.
 */
@Entity
@Table(name = "parking")
public class Parking extends AuditableEntity {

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

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "address_line_1", length = 255)
    private String addressLine1;

    @Column(name = "address_line_2", length = 255)
    private String addressLine2;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Parking() {
        // constructeur JPA
    }

    /**
     * Factory method — crée un nouveau parking avec les valeurs par défaut applicables.
     * Le {@code publicId} est généré automatiquement (UUID v4).
     */
    public static Parking create(
            final String publicId,
            final String code,
            final String name,
            final String description,
            final String addressLine1,
            final String addressLine2,
            final String postalCode,
            final String city,
            final String countryCode,
            final String timezone) {
        final Parking parking = new Parking();
        parking.publicId = publicId;
        parking.code = code;
        parking.name = name;
        parking.description = description;
        parking.addressLine1 = addressLine1;
        parking.addressLine2 = addressLine2;
        parking.postalCode = postalCode;
        parking.city = city;
        parking.countryCode = (countryCode != null && !countryCode.isBlank()) ? countryCode : "FR";
        parking.timezone = (timezone != null && !timezone.isBlank()) ? timezone : "Europe/Paris";
        parking.active = true;
        return parking;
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

    public String getDescription() {
        return description;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getCity() {
        return city;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getTimezone() {
        return timezone;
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

    public void setDescription(final String description) {
        this.description = description;
    }

    public void setAddressLine1(final String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public void setAddressLine2(final String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public void setPostalCode(final String postalCode) {
        this.postalCode = postalCode;
    }

    public void setCity(final String city) {
        this.city = city;
    }

    public void setCountryCode(final String countryCode) {
        this.countryCode = countryCode;
    }

    public void setTimezone(final String timezone) {
        this.timezone = timezone;
    }

    public void setActive(final boolean active) {
        this.active = active;
    }
}

