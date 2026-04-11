package com.azurcarpark.demo.integration.model;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link MaintenanceIncident}.
 *
 * <p>Pas de contexte Spring, pas de base de données — instanciation directe
 * via la factory method {@link MaintenanceIncident#create}.
 */
@DisplayName("MaintenanceIncident — tests unitaires")
class MaintenanceIncidentTest {

    private static final Instant DECLARED_AT = Instant.parse("2026-04-10T08:00:00Z");

    // -------------------------------------------------------------------------
    // Factory method — champs initialisés
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("create — les champs obligatoires sont correctement initialisés")
    void create_shouldInitializeMandatoryFieldsCorrectly() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getPublicId()).isEqualTo("uuid-incident-001");
        assertThat(incident.getParkingSitePublicId()).isEqualTo("site-uuid-001");
        assertThat(incident.getParkingSiteCode()).isEqualTo("SITE-NI-01");
        assertThat(incident.getEquipmentCode()).isEqualTo("EQUIP-A3");
        assertThat(incident.getIncidentType()).isEqualTo(MaintenanceIncidentType.BARRIER_STUCK_OPEN);
        assertThat(incident.getSeverity()).isEqualTo(MaintenanceSeverity.HIGH);
        assertThat(incident.getDeclaredBy()).isEqualTo("manager");
        assertThat(incident.getDeclaredAt()).isEqualTo(DECLARED_AT);
    }

    @Test
    @DisplayName("create — le statut incident initial est DECLARED")
    void create_shouldHaveInitialIncidentStatusDeclared() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getIncidentStatus()).isEqualTo(MaintenanceIncidentStatus.DECLARED);
    }

    @Test
    @DisplayName("create — le statut de synchronisation partenaire initial est NOT_SENT")
    void create_shouldHaveInitialPartnerSyncStatusNotSent() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.NOT_SENT);
    }

    @Test
    @DisplayName("create — partnerCode est null à la création")
    void create_partnerCodeShouldBeNullOnCreation() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getPartnerCode()).isNull();
    }

    @Test
    @DisplayName("create — partnerRequestId est null à la création")
    void create_partnerRequestIdShouldBeNullOnCreation() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getPartnerRequestId()).isNull();
    }

    @Test
    @DisplayName("create — lastPartnerSyncAt est null à la création")
    void create_lastPartnerSyncAtShouldBeNullOnCreation() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getLastPartnerSyncAt()).isNull();
    }

    @Test
    @DisplayName("create — l'identifiant technique est null avant persistance")
    void create_idShouldBeNullBeforePersistence() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getId()).isNull();
    }

    @Test
    @DisplayName("create — la version est null avant persistance")
    void create_versionShouldBeNullBeforePersistence() {
        final MaintenanceIncident incident = buildIncident();

        assertThat(incident.getVersion()).isNull();
    }

    @Test
    @DisplayName("create — la description optionnelle est correctement transmise")
    void create_shouldStoreOptionalDescription() {
        final MaintenanceIncident incident = MaintenanceIncident.create(
                "uuid-001", "site-uuid-001", "SITE-NI-01", "EQUIP-A3",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                "Barrière bloquée en position ouverte.",
                "manager",
                DECLARED_AT);

        assertThat(incident.getDescription()).isEqualTo("Barrière bloquée en position ouverte.");
    }

    @Test
    @DisplayName("create — la description peut être null")
    void create_descriptionCanBeNull() {
        final MaintenanceIncident incident = MaintenanceIncident.create(
                "uuid-001", "site-uuid-001", "SITE-NI-01", "EQUIP-C2",
                MaintenanceIncidentType.SENSOR_FAILURE,
                MaintenanceSeverity.LOW,
                null,
                "readonly",
                DECLARED_AT);

        assertThat(incident.getDescription()).isNull();
    }

    // -------------------------------------------------------------------------
    // Setters — transitions de statut
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("setIncidentStatus — met à jour le statut métier")
    void setIncidentStatus_shouldUpdateStatus() {
        final MaintenanceIncident incident = buildIncident();

        incident.setIncidentStatus(MaintenanceIncidentStatus.ACKNOWLEDGED);

        assertThat(incident.getIncidentStatus()).isEqualTo(MaintenanceIncidentStatus.ACKNOWLEDGED);
    }

    @Test
    @DisplayName("setIncidentStatus — peut atteindre CLOSED")
    void setIncidentStatus_shouldReachClosed() {
        final MaintenanceIncident incident = buildIncident();

        incident.setIncidentStatus(MaintenanceIncidentStatus.CLOSED);

        assertThat(incident.getIncidentStatus()).isEqualTo(MaintenanceIncidentStatus.CLOSED);
    }

    @Test
    @DisplayName("setPartnerCode — assigne le prestataire cible")
    void setPartnerCode_shouldAssignPartner() {
        final MaintenanceIncident incident = buildIncident();

        incident.setPartnerCode("AAM");

        assertThat(incident.getPartnerCode()).isEqualTo("AAM");
    }

    @Test
    @DisplayName("setPartnerRequestId — enregistre l'identifiant partenaire")
    void setPartnerRequestId_shouldStorePartnerRequestId() {
        final MaintenanceIncident incident = buildIncident();

        incident.setPartnerRequestId("AAM-2026-04001");

        assertThat(incident.getPartnerRequestId()).isEqualTo("AAM-2026-04001");
    }

    @Test
    @DisplayName("setPartnerSyncStatus(SENT) — met à jour le statut de synchronisation")
    void setPartnerSyncStatus_shouldUpdateToSent() {
        final MaintenanceIncident incident = buildIncident();

        incident.setPartnerSyncStatus(PartnerSyncStatus.SENT);

        assertThat(incident.getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.SENT);
    }

    @Test
    @DisplayName("setPartnerSyncStatus(FAILED) — l'incident reste traçable en cas d'échec")
    void setPartnerSyncStatus_shouldRemainTraceable_onFailure() {
        final MaintenanceIncident incident = buildIncident();

        incident.setPartnerSyncStatus(PartnerSyncStatus.FAILED);

        // L'incident est toujours présent avec son statut initial
        assertThat(incident.getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.FAILED);
        assertThat(incident.getIncidentStatus()).isEqualTo(MaintenanceIncidentStatus.DECLARED);
        assertThat(incident.getPublicId()).isEqualTo("uuid-incident-001");
    }

    @Test
    @DisplayName("setLastPartnerSyncAt — enregistre l'horodatage de synchronisation")
    void setLastPartnerSyncAt_shouldStoreTimestamp() {
        final MaintenanceIncident incident = buildIncident();
        final Instant syncAt = Instant.parse("2026-04-10T09:30:00Z");

        incident.setLastPartnerSyncAt(syncAt);

        assertThat(incident.getLastPartnerSyncAt()).isEqualTo(syncAt);
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private static MaintenanceIncident buildIncident() {
        return MaintenanceIncident.create(
                "uuid-incident-001",
                "site-uuid-001",
                "SITE-NI-01",
                "EQUIP-A3",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                null,
                "manager",
                DECLARED_AT);
    }
}

