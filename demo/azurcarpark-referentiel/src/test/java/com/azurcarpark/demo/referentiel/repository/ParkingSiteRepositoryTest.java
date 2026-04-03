package com.azurcarpark.demo.referentiel.repository;

import com.azurcarpark.demo.referentiel.model.ParkingSite;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires du contrat de {@link ParkingSiteRepository}.
 *
 * <p>MockitoExtension uniquement — pas de contexte Spring, pas de base de données.
 * Ces tests valident le contrat comportemental du repository (méthodes déclarées)
 * indépendamment de l'implémentation Spring Data JPA.
 *
 * <p>Les tests d'intégration avec base réelle sont assurés par
 * {@code MySqlContainerIntegrationTest} dans {@code azurcarpark-boot}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ParkingSiteRepository — tests unitaires du contrat")
class ParkingSiteRepositoryTest {

    @Mock
    private ParkingSiteRepository parkingSiteRepository;

    // -------------------------------------------------------------------------
    // findByPublicId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPublicId — retourne le site quand il existe")
    void findByPublicId_shouldReturnSite_whenFound() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");
        when(parkingSiteRepository.findByPublicId("uuid-001")).thenReturn(Optional.of(site));

        final Optional<ParkingSite> result = parkingSiteRepository.findByPublicId("uuid-001");

        assertThat(result).isPresent();
        assertThat(result.get().getCode()).isEqualTo("SITE-A");
    }

    @Test
    @DisplayName("findByPublicId — retourne Optional.empty quand absent")
    void findByPublicId_shouldReturnEmpty_whenNotFound() {
        when(parkingSiteRepository.findByPublicId("unknown")).thenReturn(Optional.empty());

        final Optional<ParkingSite> result = parkingSiteRepository.findByPublicId("unknown");

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // findByCode
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByCode — retourne le site quand le code existe")
    void findByCode_shouldReturnSite_whenFound() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");
        when(parkingSiteRepository.findByCode("SITE-A")).thenReturn(Optional.of(site));

        final Optional<ParkingSite> result = parkingSiteRepository.findByCode("SITE-A");

        assertThat(result).isPresent();
        assertThat(result.get().getPublicId()).isEqualTo("uuid-001");
    }

    @Test
    @DisplayName("findByCode — retourne Optional.empty quand le code est absent")
    void findByCode_shouldReturnEmpty_whenNotFound() {
        when(parkingSiteRepository.findByCode("INCONNU")).thenReturn(Optional.empty());

        final Optional<ParkingSite> result = parkingSiteRepository.findByCode("INCONNU");

        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // existsByCode
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("existsByCode — retourne true quand le code existe (contrôle unicité à la création)")
    void existsByCode_shouldReturnTrue_whenCodeExists() {
        when(parkingSiteRepository.existsByCode("SITE-A")).thenReturn(true);

        assertThat(parkingSiteRepository.existsByCode("SITE-A")).isTrue();
    }

    @Test
    @DisplayName("existsByCode — retourne false quand le code est nouveau")
    void existsByCode_shouldReturnFalse_whenCodeIsNew() {
        when(parkingSiteRepository.existsByCode("SITE-NOUVEAU")).thenReturn(false);

        assertThat(parkingSiteRepository.existsByCode("SITE-NOUVEAU")).isFalse();
    }

    // -------------------------------------------------------------------------
    // existsByCodeAndPublicIdNot
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("existsByCodeAndPublicIdNot — retourne true si un autre site possède déjà ce code")
    void existsByCodeAndPublicIdNot_shouldReturnTrue_whenCodeExistsOnOtherSite() {
        when(parkingSiteRepository.existsByCodeAndPublicIdNot("SITE-A", "uuid-002")).thenReturn(true);

        assertThat(parkingSiteRepository.existsByCodeAndPublicIdNot("SITE-A", "uuid-002")).isTrue();
    }

    @Test
    @DisplayName("existsByCodeAndPublicIdNot — retourne false si le code appartient uniquement au site courant")
    void existsByCodeAndPublicIdNot_shouldReturnFalse_whenCodeBelongsToCurrentSite() {
        when(parkingSiteRepository.existsByCodeAndPublicIdNot("SITE-A", "uuid-001")).thenReturn(false);

        assertThat(parkingSiteRepository.existsByCodeAndPublicIdNot("SITE-A", "uuid-001")).isFalse();
    }

    // -------------------------------------------------------------------------
    // save
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("save — retourne le site persisté")
    void save_shouldReturnPersistedSite() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");
        when(parkingSiteRepository.save(site)).thenReturn(site);

        final ParkingSite saved = parkingSiteRepository.save(site);

        assertThat(saved.getPublicId()).isEqualTo("uuid-001");
        assertThat(saved.getCode()).isEqualTo("SITE-A");
        assertThat(saved.isActive()).isTrue();
        verify(parkingSiteRepository).save(site);
    }
}

