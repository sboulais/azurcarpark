package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.ParkingSite;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingSiteRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingSiteResponse;
import com.azurcarpark.demo.referentiel.repository.ParkingSiteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de {@link ParkingSiteService}.
 *
 * <p>MockitoExtension uniquement — pas de contexte Spring Boot, pas de base de données.
 * Le contexte de sécurité est simulé via {@link SecurityContextHolder}.
 *
 * <p>{@code LENIENT} : les stubs SecurityContext déclarés dans {@code @BeforeEach}
 * ne sont pas tous nécessaires pour les tests en lecture seule (findByPublicId).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ParkingSiteService — tests unitaires")
class ParkingSiteServiceTest {

    @Mock
    private ParkingSiteRepository parkingSiteRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private ParkingSiteService parkingSiteService;

    @BeforeEach
    void setUp() {
        final Authentication mockAuth = mock(Authentication.class);
        when(mockAuth.getName()).thenReturn("manager");
        when(mockAuth.isAuthenticated()).thenReturn(true);
        when(mockAuth.getPrincipal()).thenReturn("manager");
        final SecurityContext mockContext = mock(SecurityContext.class);
        when(mockContext.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(mockContext);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // -------------------------------------------------------------------------
    // create
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("create — succès : retourne le site créé avec publicId généré et statut actif")
    void create_shouldReturnParkingSiteResponse_whenCodeIsNew() {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-A", "Site Alpha");
        when(parkingSiteRepository.existsByCode("SITE-A")).thenReturn(false);
        when(parkingSiteRepository.save(any(ParkingSite.class))).thenAnswer(inv -> {
            final ParkingSite s = inv.getArgument(0);
            setId(s, 1L);
            return s;
        });

        // when
        final ParkingSiteResponse response = parkingSiteService.create(request);

        // then
        assertThat(response.code()).isEqualTo("SITE-A");
        assertThat(response.name()).isEqualTo("Site Alpha");
        assertThat(response.active()).isTrue();
        assertThat(response.publicId()).isNotBlank();
    }

    @Test
    @DisplayName("create — émet un événement ENTITY_CREATED avec l'utilisateur courant")
    void create_shouldEmitEntityCreatedAuditEvent() {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-B", "Site Beta");
        when(parkingSiteRepository.existsByCode("SITE-B")).thenReturn(false);
        when(parkingSiteRepository.save(any(ParkingSite.class))).thenAnswer(inv -> {
            final ParkingSite s = inv.getArgument(0);
            setId(s, 2L);
            return s;
        });
        final ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);

        // when
        parkingSiteService.create(request);

        // then
        verify(auditService).record(captor.capture());
        final AuditEvent event = captor.getValue();
        assertThat(event.eventType()).isEqualTo("ENTITY_CREATED");
        assertThat(event.domain()).isEqualTo("REFERENTIEL");
        assertThat(event.entityType()).isEqualTo("PARKING_SITE");
        assertThat(event.action()).isEqualTo("CREATE");
        assertThat(event.outcome()).isEqualTo("SUCCESS");
        assertThat(event.performedBy()).isEqualTo("manager");
    }

    @Test
    @DisplayName("create — lève BusinessConflictException si le code existe déjà")
    void create_shouldThrowBusinessConflict_whenCodeAlreadyExists() {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-A", "Doublon");
        when(parkingSiteRepository.existsByCode("SITE-A")).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> parkingSiteService.create(request))
                .isInstanceOf(BusinessConflictException.class);
        verify(parkingSiteRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    // -------------------------------------------------------------------------
    // findByPublicId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPublicId — retourne le site quand il existe")
    void findByPublicId_shouldReturnSite_whenFound() {
        // given
        final ParkingSite site = buildSavedSite(1L, "uuid-001", "SITE-A");
        when(parkingSiteRepository.findByPublicId("uuid-001")).thenReturn(Optional.of(site));

        // when
        final ParkingSiteResponse response = parkingSiteService.findByPublicId("uuid-001");

        // then
        assertThat(response.publicId()).isEqualTo("uuid-001");
        assertThat(response.code()).isEqualTo("SITE-A");
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("findByPublicId — lève ResourceNotFoundException si le site est absent")
    void findByPublicId_shouldThrowResourceNotFound_whenNotFound() {
        // given
        when(parkingSiteRepository.findByPublicId("unknown")).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> parkingSiteService.findByPublicId("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // deactivate
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("deactivate — désactive logiquement le site et émet STATUS_CHANGED")
    void deactivate_shouldSetActiveFalseAndEmitAuditEvent() {
        // given
        final ParkingSite site = buildSavedSite(1L, "uuid-001", "SITE-A");
        when(parkingSiteRepository.findByPublicId("uuid-001")).thenReturn(Optional.of(site));
        when(parkingSiteRepository.save(any())).thenReturn(site);

        // when
        parkingSiteService.deactivate("uuid-001");

        // then
        assertThat(site.isActive()).isFalse();
        verify(auditService).record(argThat(e ->
                "STATUS_CHANGED".equals(e.eventType()) && "DEACTIVATE".equals(e.action())));
    }

    @Test
    @DisplayName("deactivate — la suppression physique n'est jamais appelée")
    void deactivate_shouldNeverCallPhysicalDelete() {
        // given
        final ParkingSite site = buildSavedSite(1L, "uuid-001", "SITE-A");
        when(parkingSiteRepository.findByPublicId("uuid-001")).thenReturn(Optional.of(site));
        when(parkingSiteRepository.save(any())).thenReturn(site);

        // when
        parkingSiteService.deactivate("uuid-001");

        // then — aucune méthode de suppression physique ne doit être appelée
        verify(parkingSiteRepository, never()).delete(any(ParkingSite.class));
        verify(parkingSiteRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("deactivate — lève ResourceNotFoundException si le site est absent")
    void deactivate_shouldThrowResourceNotFound_whenNotFound() {
        // given
        when(parkingSiteRepository.findByPublicId("unknown")).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> parkingSiteService.deactivate("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // Utilitaires de test
    // -------------------------------------------------------------------------

    /**
     * Construit un ParkingSite avec un identifiant technique fixé par réflexion
     * (l'id est normalement géré par JPA via AUTO_INCREMENT).
     */
    private static ParkingSite buildSavedSite(final Long id, final String publicId, final String code) {
        final ParkingSite site = ParkingSite.create(publicId, code, "Site de test");
        setId(site, id);
        return site;
    }

    private static void setId(final ParkingSite site, final Long id) {
        try {
            final Field field = ParkingSite.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(site, id);
        } catch (final NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException("Impossible de définir l'id du site en test", e);
        }
    }
}

