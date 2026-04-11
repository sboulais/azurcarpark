package com.azurcarpark.demo.integration.model;

import com.azurcarpark.demo.common.audit.model.AuditableEntity;
import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Entité JPA représentant un incident d'équipement déclaré sur un site de parking.
 *
 * <p>Un incident matérialise une panne ou un dysfonctionnement d'un équipement
 * (barrière, capteur, etc.) sur un site de parking de la métropole de Nice.
 * Il est relié à un prestataire de maintenance cible et suit son cycle de vie
 * jusqu'à résolution.
 *
 * <p>Conception :
 * <ul>
 *   <li>Le rattachement au site de parking se fait par {@code parkingSitePublicId} et
 *       {@code parkingSiteCode} (références par valeur, pas de FK JPA — évite la
 *       dépendance croisée entre modules).</li>
 *   <li>Le rattachement à l'équipement se fait par {@code equipmentCode} (générique —
 *       non limité aux barrières).</li>
 *   <li>Le modèle n'est pas limité à AAM : {@code partnerCode} identifie le prestataire
 *       cible de manière générique (ex. {@code "AAM"}, {@code "BRM"}).</li>
 *   <li>{@code partnerRequestId} est renseigné uniquement après une transmission réussie.</li>
 *   <li>Le statut métier ({@link MaintenanceIncidentStatus}) et le statut de synchronisation
 *       partenaire ({@link PartnerSyncStatus}) sont volontairement séparés pour éviter toute
 *       ambiguïté entre le cycle de vie fonctionnel et l'état technique de transmission.</li>
 *   <li>Toute déclaration reste traçable même en cas d'échec de transmission :
 *       {@link PartnerSyncStatus#FAILED} matérialise l'échec sans supprimer l'incident.</li>
 * </ul>
 *
 * <p>Utiliser la factory method {@link #create} — le constructeur par défaut est réservé à JPA.
 */
@Entity
@Table(name = "maintenance_incident")
public class MaintenanceIncident extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * Identifiant public UUID v4 — exposé dans les APIs ; ne jamais exposer {@code id}.
     */
    @Column(name = "public_id", nullable = false, updatable = false, length = 36)
    private String publicId;

    /**
     * Identifiant public UUID du site de parking concerné (référence à {@code ParkingSite.publicId}).
     * Pas de FK JPA — le module integration ne dépend pas du module referentiel.
     */
    @Column(name = "parking_site_public_id", nullable = false, updatable = false, length = 36)
    private String parkingSitePublicId;

    /**
     * Code métier du site de parking concerné (référence à {@code ParkingSite.code}).
     * Conservé en complément de {@code parkingSitePublicId} pour la lisibilité des logs.
     */
    @Column(name = "parking_site_code", nullable = false, length = 50)
    private String parkingSiteCode;

    /**
     * Code de l'équipement en panne (barrière, capteur, portique, etc.).
     * Générique — non limité aux barrières AAM.
     */
    @Column(name = "equipment_code", nullable = false, length = 100)
    private String equipmentCode;

    /**
     * Type d'incident — réutilise l'enum interne déjà défini en P2.042.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 50)
    private MaintenanceIncidentType incidentType;

    /**
     * Niveau de criticité — réutilise l'enum interne déjà défini en P2.042.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private MaintenanceSeverity severity;

    /**
     * Statut métier courant du cycle de vie de l'incident.
     * Vaut {@link MaintenanceIncidentStatus#DECLARED} à la création.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "incident_status", nullable = false, length = 50)
    private MaintenanceIncidentStatus incidentStatus;

    /**
     * Description libre optionnelle fournie par le déclarant.
     */
    @Column(name = "description", length = 500)
    private String description;

    /**
     * Identifiant de l'utilisateur ayant déclaré l'incident (login ou nom).
     */
    @Column(name = "declared_by", nullable = false, length = 100)
    private String declaredBy;

    /**
     * Horodatage de déclaration de l'incident (UTC recommandé).
     */
    @Column(name = "declared_at", nullable = false)
    private Instant declaredAt;

    /**
     * Code du prestataire de maintenance cible (ex. {@code "AAM"}).
     * {@code null} si aucun prestataire n'est encore assigné.
     */
    @Column(name = "partner_code", length = 50)
    private String partnerCode;

    /**
     * Statut de synchronisation technique avec le prestataire.
     * Vaut {@link PartnerSyncStatus#NOT_SENT} à la création.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "partner_sync_status", nullable = false, length = 30)
    private PartnerSyncStatus partnerSyncStatus;

    /**
     * Identifiant de suivi attribué par le partenaire lors de la transmission.
     * {@code null} tant que la transmission n'a pas abouti.
     */
    @Column(name = "partner_request_id", length = 100)
    private String partnerRequestId;

    /**
     * Horodatage de la dernière synchronisation avec le prestataire.
     * {@code null} si aucune synchronisation n'a encore eu lieu.
     */
    @Column(name = "last_partner_sync_at")
    private Instant lastPartnerSyncAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /**
     * Constructeur réservé à JPA — ne pas utiliser directement.
     * Utiliser la factory method {@link #create}.
     */
    protected MaintenanceIncident() {
        // constructeur JPA
    }

    /**
     * Factory method — crée un nouvel incident d'équipement à l'état initial.
     *
     * <p>Valeurs initiales imposées :
     * <ul>
     *   <li>{@code incidentStatus} = {@link MaintenanceIncidentStatus#DECLARED}</li>
     *   <li>{@code partnerSyncStatus} = {@link PartnerSyncStatus#NOT_SENT}</li>
     *   <li>{@code partnerCode} = {@code null} (assigné ultérieurement en P2.054)</li>
     *   <li>{@code partnerRequestId} = {@code null} (renseigné après transmission réussie)</li>
     *   <li>{@code lastPartnerSyncAt} = {@code null} (renseigné après la première synchronisation)</li>
     * </ul>
     *
     * @param publicId            identifiant public UUID v4 (généré par le service appelant)
     * @param parkingSitePublicId identifiant public UUID du site de parking concerné
     * @param parkingSiteCode     code métier du site de parking concerné
     * @param equipmentCode       code de l'équipement en panne
     * @param incidentType        type d'incident
     * @param severity            niveau de criticité
     * @param description         description libre optionnelle (peut être {@code null})
     * @param declaredBy          identifiant de l'utilisateur déclarant
     * @param declaredAt          horodatage de déclaration
     * @return une nouvelle instance non encore persistée
     */
    public static MaintenanceIncident create(
            final String publicId,
            final String parkingSitePublicId,
            final String parkingSiteCode,
            final String equipmentCode,
            final MaintenanceIncidentType incidentType,
            final MaintenanceSeverity severity,
            final String description,
            final String declaredBy,
            final Instant declaredAt) {

        final MaintenanceIncident incident = new MaintenanceIncident();
        incident.publicId = publicId;
        incident.parkingSitePublicId = parkingSitePublicId;
        incident.parkingSiteCode = parkingSiteCode;
        incident.equipmentCode = equipmentCode;
        incident.incidentType = incidentType;
        incident.severity = severity;
        incident.description = description;
        incident.declaredBy = declaredBy;
        incident.declaredAt = declaredAt;
        incident.incidentStatus = MaintenanceIncidentStatus.DECLARED;
        incident.partnerSyncStatus = PartnerSyncStatus.NOT_SENT;
        return incident;
    }

    // -------------------------------------------------------------------------
    // Getters
    // -------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getParkingSitePublicId() {
        return parkingSitePublicId;
    }

    public String getParkingSiteCode() {
        return parkingSiteCode;
    }

    public String getEquipmentCode() {
        return equipmentCode;
    }

    public MaintenanceIncidentType getIncidentType() {
        return incidentType;
    }

    public MaintenanceSeverity getSeverity() {
        return severity;
    }

    public MaintenanceIncidentStatus getIncidentStatus() {
        return incidentStatus;
    }

    public String getDescription() {
        return description;
    }

    public String getDeclaredBy() {
        return declaredBy;
    }

    public Instant getDeclaredAt() {
        return declaredAt;
    }

    public String getPartnerCode() {
        return partnerCode;
    }

    public PartnerSyncStatus getPartnerSyncStatus() {
        return partnerSyncStatus;
    }

    public String getPartnerRequestId() {
        return partnerRequestId;
    }

    public Instant getLastPartnerSyncAt() {
        return lastPartnerSyncAt;
    }

    public Long getVersion() {
        return version;
    }

    // -------------------------------------------------------------------------
    // Setters (usage restreint au service)
    // -------------------------------------------------------------------------

    /**
     * Met à jour le statut métier de l'incident.
     *
     * @param incidentStatus nouveau statut dans le cycle de vie métier
     */
    public void setIncidentStatus(final MaintenanceIncidentStatus incidentStatus) {
        this.incidentStatus = incidentStatus;
    }

    /**
     * Assigne le prestataire de maintenance cible.
     *
     * @param partnerCode code du prestataire (ex. {@code "AAM"})
     */
    public void setPartnerCode(final String partnerCode) {
        this.partnerCode = partnerCode;
    }

    /**
     * Met à jour le statut de synchronisation technique avec le prestataire.
     *
     * @param partnerSyncStatus nouveau statut de synchronisation
     */
    public void setPartnerSyncStatus(final PartnerSyncStatus partnerSyncStatus) {
        this.partnerSyncStatus = partnerSyncStatus;
    }

    /**
     * Enregistre l'identifiant de suivi attribué par le partenaire après transmission réussie.
     *
     * @param partnerRequestId identifiant partenaire (ex. {@code "AAM-2026-04001"})
     */
    public void setPartnerRequestId(final String partnerRequestId) {
        this.partnerRequestId = partnerRequestId;
    }

    /**
     * Enregistre l'horodatage de la dernière synchronisation avec le prestataire.
     *
     * @param lastPartnerSyncAt horodatage UTC de la dernière synchronisation
     */
    public void setLastPartnerSyncAt(final Instant lastPartnerSyncAt) {
        this.lastPartnerSyncAt = lastPartnerSyncAt;
    }
}

