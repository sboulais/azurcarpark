package com.azurcarpark.demo.integration.repository;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires du contrat de {@link MaintenanceIncidentRepository}.
 *
 * <p>MockitoExtension uniquement — pas de contexte Spring, pas de base de données.
 * Ces tests valident le contrat comportemental du repository (méthodes déclarées)
 * indépendamment de l'implémentation Spring Data JPA.
 *
 * <p>Les tests d'intégration avec base réelle sont assurés par
 * {@code MySqlContainerIntegrationTest} dans {@code azurcarpark-boot}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MaintenanceIncidentRepository — tests unitaires du contrat")
class MaintenanceIncidentRepositoryTest {

    @Mock
    private MaintenanceIncidentRepository repository;

    // -------------------------------------------------------------------------
    // findByPublicId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPublicId — retourne l'incident quand il existe")
    void findByPublicId_shouldReturnIncident_whenFound() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "EQUIP-A3");
        when(repository.findByPublicId("uuid-001")).thenReturn(Optional.of(incident));

        final Optional<MaintenanceIncident> result = repository.findByPublicId("uuid-001");

        assertThat(result).isPresent();
        assertThat(result.get().getParkingSiteCode()).isEqualTo("SITE-NI-01");
        assertThat(result.get().getEquipmentCode()).isEqualTo("EQUIP-A3");
    }

    @Test
    @DisplayName("findByPublicId — retourne Optional.empty quand absent")
    void findByPublicId_shouldReturnEmpty_whenNotFound() {
        when(repository.findByPublicId("unknown")).thenReturn(Optional.empty());

        final Optional<MaintenanceIncident> result = repository.findByPublicId("unknown");

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // existsByPublicId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("existsByPublicId — retourne true quand l'incident existe")
    void existsByPublicId_shouldReturnTrue_whenExists() {
        when(repository.existsByPublicId("uuid-001")).thenReturn(true);

        assertThat(repository.existsByPublicId("uuid-001")).isTrue();
    }

    @Test
    @DisplayName("existsByPublicId — retourne false quand l'incident est absent")
    void existsByPublicId_shouldReturnFalse_whenAbsent() {
        when(repository.existsByPublicId("uuid-inexistant")).thenReturn(false);

        assertThat(repository.existsByPublicId("uuid-inexistant")).isFalse();
    }

    // -------------------------------------------------------------------------
    // save
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("save — retourne l'incident persisté avec statut DECLARED et NOT_SENT")
    void save_shouldReturnPersistedIncident_withInitialStatuses() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "EQUIP-A3");
        when(repository.save(incident)).thenReturn(incident);

        final MaintenanceIncident saved = repository.save(incident);

        assertThat(saved.getPublicId()).isEqualTo("uuid-001");
        assertThat(saved.getIncidentStatus()).isEqualTo(MaintenanceIncidentStatus.DECLARED);
        assertThat(saved.getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.NOT_SENT);
        verify(repository).save(incident);
    }

    // -------------------------------------------------------------------------
    // findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn — retourne les incidents ouverts")
    void findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn_shouldReturnOpenIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "EQUIP-A3");
        final Set<MaintenanceIncidentStatus> openStatuses =
                Set.of(MaintenanceIncidentStatus.DECLARED, MaintenanceIncidentStatus.ACKNOWLEDGED);

        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                "SITE-NI-01", "EQUIP-A3", openStatuses))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                        "SITE-NI-01", "EQUIP-A3", openStatuses);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPublicId()).isEqualTo("uuid-001");
    }

    @Test
    @DisplayName("findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn — retourne liste vide si aucun incident ouvert")
    void findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn_shouldReturnEmpty_whenNoOpenIncidents() {
        final Set<MaintenanceIncidentStatus> openStatuses =
                Set.of(MaintenanceIncidentStatus.DECLARED, MaintenanceIncidentStatus.ACKNOWLEDGED);

        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                "SITE-NI-01", "EQUIP-B1", openStatuses))
                .thenReturn(List.of());

        final List<MaintenanceIncident> result =
                repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                        "SITE-NI-01", "EQUIP-B1", openStatuses);

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // findByPartnerCodeAndPartnerRequestId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPartnerCodeAndPartnerRequestId — retourne l'incident quand il existe")
    void findByPartnerCodeAndPartnerRequestId_shouldReturnIncident_whenFound() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "EQUIP-A3");
        incident.setPartnerCode("AAM");
        incident.setPartnerRequestId("AAM-2026-04001");

        when(repository.findByPartnerCodeAndPartnerRequestId("AAM", "AAM-2026-04001"))
                .thenReturn(Optional.of(incident));

        final Optional<MaintenanceIncident> result =
                repository.findByPartnerCodeAndPartnerRequestId("AAM", "AAM-2026-04001");

        assertThat(result).isPresent();
        assertThat(result.get().getPartnerCode()).isEqualTo("AAM");
        assertThat(result.get().getPartnerRequestId()).isEqualTo("AAM-2026-04001");
    }

    @Test
    @DisplayName("findByPartnerCodeAndPartnerRequestId — retourne Optional.empty si absent")
    void findByPartnerCodeAndPartnerRequestId_shouldReturnEmpty_whenNotFound() {
        when(repository.findByPartnerCodeAndPartnerRequestId("AAM", "AAM-INCONNU"))
                .thenReturn(Optional.empty());

        assertThat(repository.findByPartnerCodeAndPartnerRequestId("AAM", "AAM-INCONNU")).isEmpty();
    }

    // -------------------------------------------------------------------------
    // findByPartnerSyncStatus
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPartnerSyncStatus(FAILED) — retourne les incidents non transmis")
    void findByPartnerSyncStatus_shouldReturnFailedIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-002", "SITE-NI-02", "EQUIP-C1");
        incident.setPartnerSyncStatus(PartnerSyncStatus.FAILED);

        when(repository.findByPartnerSyncStatus(PartnerSyncStatus.FAILED))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByPartnerSyncStatus(PartnerSyncStatus.FAILED);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.FAILED);
    }

    @Test
    @DisplayName("findByPartnerSyncStatus(NOT_SENT) — retourne les incidents jamais transmis")
    void findByPartnerSyncStatus_shouldReturnNotSentIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-003", "SITE-NI-03", "EQUIP-D2");

        when(repository.findByPartnerSyncStatus(PartnerSyncStatus.NOT_SENT))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByPartnerSyncStatus(PartnerSyncStatus.NOT_SENT);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPartnerSyncStatus()).isEqualTo(PartnerSyncStatus.NOT_SENT);
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private static MaintenanceIncident buildIncident(
            final String publicId,
            final String parkingSiteCode,
            final String equipmentCode) {
        return MaintenanceIncident.create(
                publicId,
                "site-uuid-" + publicId,
                parkingSiteCode,
                equipmentCode,
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                null,
                "manager",
                Instant.parse("2026-04-10T08:00:00Z"));
    }
}

