package com.azurcarpark.demo.referentiel.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link ParkingSite}.
 *
 * <p>Pas de contexte Spring, pas de base de données — instanciation directe
 * via la factory method {@link ParkingSite#create(String, String, String)}.
 */
@DisplayName("ParkingSite — tests unitaires")
class ParkingSiteTest {

    @Test
    @DisplayName("create — le site est actif par défaut")
    void create_shouldBeActiveByDefault() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        assertThat(site.isActive()).isTrue();
    }

    @Test
    @DisplayName("create — les champs sont correctement initialisés")
    void create_shouldInitializeFieldsCorrectly() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        assertThat(site.getPublicId()).isEqualTo("uuid-001");
        assertThat(site.getCode()).isEqualTo("SITE-A");
        assertThat(site.getName()).isEqualTo("Site Alpha");
    }

    @Test
    @DisplayName("create — l'identifiant technique est null avant persistance")
    void create_idShouldBeNullBeforePersistence() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        assertThat(site.getId()).isNull();
    }

    @Test
    @DisplayName("create — la version est null avant persistance")
    void create_versionShouldBeNullBeforePersistence() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        assertThat(site.getVersion()).isNull();
    }

    @Test
    @DisplayName("setActive(false) — désactive logiquement le site")
    void setActive_shouldDeactivateSite() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        site.setActive(false);

        assertThat(site.isActive()).isFalse();
    }

    @Test
    @DisplayName("setCode — met à jour le code du site")
    void setCode_shouldUpdateCode() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        site.setCode("SITE-B");

        assertThat(site.getCode()).isEqualTo("SITE-B");
    }

    @Test
    @DisplayName("setName — met à jour le libellé du site")
    void setName_shouldUpdateName() {
        final ParkingSite site = ParkingSite.create("uuid-001", "SITE-A", "Site Alpha");

        site.setName("Site Beta");

        assertThat(site.getName()).isEqualTo("Site Beta");
    }
}

