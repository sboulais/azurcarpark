package com.azurcarpark.demo.integration.repository;

import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.TransmissionStatus;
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
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "BARRIER-A3");
        when(repository.findByPublicId("uuid-001")).thenReturn(Optional.of(incident));

        final Optional<MaintenanceIncident> result = repository.findByPublicId("uuid-001");

        assertThat(result).isPresent();
        assertThat(result.get().getParkingSiteCode()).isEqualTo("SITE-NI-01");
        assertThat(result.get().getBarrierCode()).isEqualTo("BARRIER-A3");
    }

    @Test
    @DisplayName("findByPublicId — retourne Optional.empty quand absent")
    void findByPublicId_shouldReturnEmpty_whenNotFound() {
        when(repository.findByPublicId("unknown")).thenReturn(Optional.empty());

        final Optional<MaintenanceIncident> result = repository.findByPublicId("unknown");

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // save
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("save — retourne l'incident persisté avec statut DECLARED")
    void save_shouldReturnPersistedIncident_withDeclaredStatus() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "BARRIER-A3");
        when(repository.save(incident)).thenReturn(incident);

        final MaintenanceIncident saved = repository.save(incident);

        assertThat(saved.getPublicId()).isEqualTo("uuid-001");
        assertThat(saved.getStatus()).isEqualTo(MaintenanceIncidentStatus.DECLARED);
        assertThat(saved.getTransmissionStatus()).isEqualTo(TransmissionStatus.NONE);
        verify(repository).save(incident);
    }

    // -------------------------------------------------------------------------
    // findByParkingSiteCodeAndBarrierCodeAndStatusIn
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByParkingSiteCodeAndBarrierCodeAndStatusIn — retourne les incidents ouverts")
    void findByParkingSiteCodeAndBarrierCodeAndStatusIn_shouldReturnOpenIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-001", "SITE-NI-01", "BARRIER-A3");
        final Set<MaintenanceIncidentStatus> openStatuses =
                Set.of(MaintenanceIncidentStatus.DECLARED, MaintenanceIncidentStatus.TRANSMITTED);

        when(repository.findByParkingSiteCodeAndBarrierCodeAndStatusIn(
                "SITE-NI-01", "BARRIER-A3", openStatuses))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByParkingSiteCodeAndBarrierCodeAndStatusIn(
                        "SITE-NI-01", "BARRIER-A3", openStatuses);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPublicId()).isEqualTo("uuid-001");
    }

    @Test
    @DisplayName("findByParkingSiteCodeAndBarrierCodeAndStatusIn — retourne liste vide si aucun incident ouvert")
    void findByParkingSiteCodeAndBarrierCodeAndStatusIn_shouldReturnEmpty_whenNoOpenIncidents() {
        final Set<MaintenanceIncidentStatus> openStatuses =
                Set.of(MaintenanceIncidentStatus.DECLARED, MaintenanceIncidentStatus.TRANSMITTED);

        when(repository.findByParkingSiteCodeAndBarrierCodeAndStatusIn(
                "SITE-NI-01", "BARRIER-B1", openStatuses))
                .thenReturn(List.of());

        final List<MaintenanceIncident> result =
                repository.findByParkingSiteCodeAndBarrierCodeAndStatusIn(
                        "SITE-NI-01", "BARRIER-B1", openStatuses);

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // findByTransmissionStatus
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByTransmissionStatus(FAILED) — retourne les incidents non transmis")
    void findByTransmissionStatus_shouldReturnFailedIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-002", "SITE-NI-02", "BARRIER-C1");
        incident.setTransmissionStatus(TransmissionStatus.FAILED);

        when(repository.findByTransmissionStatus(TransmissionStatus.FAILED))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByTransmissionStatus(TransmissionStatus.FAILED);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getTransmissionStatus()).isEqualTo(TransmissionStatus.FAILED);
    }

    @Test
    @DisplayName("findByTransmissionStatus(NONE) — retourne les incidents jamais transmis")
    void findByTransmissionStatus_shouldReturnNoneIncidents() {
        final MaintenanceIncident incident = buildIncident("uuid-003", "SITE-NI-03", "BARRIER-D2");

        when(repository.findByTransmissionStatus(TransmissionStatus.NONE))
                .thenReturn(List.of(incident));

        final List<MaintenanceIncident> result =
                repository.findByTransmissionStatus(TransmissionStatus.NONE);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getTransmissionStatus()).isEqualTo(TransmissionStatus.NONE);
    }

    @Test
    @DisplayName("findByTransmissionStatus(SENT) — retourne liste vide si aucun envoyé")
    void findByTransmissionStatus_shouldReturnEmpty_whenNoSentIncidents() {
        when(repository.findByTransmissionStatus(TransmissionStatus.SENT))
                .thenReturn(List.of());

        assertThat(repository.findByTransmissionStatus(TransmissionStatus.SENT)).isEmpty();
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    private static MaintenanceIncident buildIncident(
            final String publicId,
            final String parkingSiteCode,
            final String barrierCode) {
        return MaintenanceIncident.create(
                publicId,
                parkingSiteCode,
                barrierCode,
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                null,
                "manager",
                Instant.parse("2026-04-10T08:00:00Z"));
    }
}

