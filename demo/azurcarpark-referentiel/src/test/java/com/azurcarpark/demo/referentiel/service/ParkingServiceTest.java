package com.azurcarpark.demo.referentiel.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.Parking;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingResponse;
import com.azurcarpark.demo.referentiel.model.dto.UpdateParkingRequest;
import com.azurcarpark.demo.referentiel.repository.ParkingRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de {@link ParkingService}.
 *
 * <p>MockitoExtension uniquement — pas de contexte Spring Boot, pas de base de données.
 * Le contexte de sécurité est simulé via {@link SecurityContextHolder}.
 *
 * <p>{@code LENIENT} : les stubs SecurityContext déclarés dans {@code @BeforeEach}
 * ne sont pas tous nécessaires pour les tests en lecture seule (findAll, findByPublicId)
 * qui n'atteignent pas {@code resolveCurrentUser()}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ParkingService — tests unitaires")
class ParkingServiceTest {

    @Mock
    private ParkingRepository parkingRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private ParkingService parkingService;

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
    @DisplayName("create — succès : retourne le parking créé avec les valeurs par défaut")
    void create_shouldReturnParkingResponse_whenCodeIsNew() {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P001", "Parking Nice Centre", null, null, null, null, null, "FR", null);
        when(parkingRepository.existsByCode("P001")).thenReturn(false);
        when(parkingRepository.save(any(Parking.class))).thenAnswer(inv -> {
            final Parking p = inv.getArgument(0);
            setId(p, 1L);
            return p;
        });

        // when
        final ParkingResponse response = parkingService.create(request);

        // then
        assertThat(response.code()).isEqualTo("P001");
        assertThat(response.name()).isEqualTo("Parking Nice Centre");
        assertThat(response.countryCode()).isEqualTo("FR");
        assertThat(response.timezone()).isEqualTo("Europe/Paris");
        assertThat(response.active()).isTrue();
        assertThat(response.publicId()).isNotBlank();
    }

    @Test
    @DisplayName("create — émet un événement ENTITY_CREATED avec l'utilisateur courant")
    void create_shouldEmitEntityCreatedAuditEvent() {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P002", "Parking Gare", null, null, null, null, null, null, null);
        when(parkingRepository.existsByCode("P002")).thenReturn(false);
        when(parkingRepository.save(any(Parking.class))).thenAnswer(inv -> {
            final Parking p = inv.getArgument(0);
            setId(p, 2L);
            return p;
        });
        final ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);

        // when
        parkingService.create(request);

        // then
        verify(auditService).record(captor.capture());
        final AuditEvent event = captor.getValue();
        assertThat(event.eventType()).isEqualTo("ENTITY_CREATED");
        assertThat(event.domain()).isEqualTo("REFERENTIEL");
        assertThat(event.entityType()).isEqualTo("PARKING");
        assertThat(event.action()).isEqualTo("CREATE");
        assertThat(event.outcome()).isEqualTo("SUCCESS");
        assertThat(event.performedBy()).isEqualTo("manager");
    }

    @Test
    @DisplayName("create — lève BusinessConflictException si le code existe déjà")
    void create_shouldThrowBusinessConflict_whenCodeAlreadyExists() {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P001", "Doublon", null, null, null, null, null, null, null);
        when(parkingRepository.existsByCode("P001")).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> parkingService.create(request))
                .isInstanceOf(BusinessConflictException.class);
        verify(parkingRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }

    // -------------------------------------------------------------------------
    // findAll
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findAll — retourne une page de ParkingResponse")
    void findAll_shouldReturnPagedParkings() {
        // given
        final Parking parking = buildSavedParking(1L, "uuid-1", "P001");
        when(parkingRepository.findAll(any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(parking)));

        // when
        final Page<ParkingResponse> result = parkingService.findAll(PageRequest.of(0, 20));

        // then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).code()).isEqualTo("P001");
    }

    // -------------------------------------------------------------------------
    // findByPublicId
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("findByPublicId — retourne le parking quand il existe")
    void findByPublicId_shouldReturnParking_whenFound() {
        // given
        final Parking parking = buildSavedParking(1L, "uuid-abc", "P001");
        when(parkingRepository.findByPublicId("uuid-abc")).thenReturn(Optional.of(parking));

        // when
        final ParkingResponse response = parkingService.findByPublicId("uuid-abc");

        // then
        assertThat(response.publicId()).isEqualTo("uuid-abc");
        assertThat(response.code()).isEqualTo("P001");
    }

    @Test
    @DisplayName("findByPublicId — lève ResourceNotFoundException si absent")
    void findByPublicId_shouldThrowResourceNotFound_whenNotFound() {
        // given
        when(parkingRepository.findByPublicId("unknown")).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> parkingService.findByPublicId("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // update
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("update — succès : met à jour les champs et retourne le parking")
    void update_shouldReturnUpdatedParking_whenValid() {
        // given
        final Parking existing = buildSavedParking(1L, "uuid-1", "P001");
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P001", "Nouveau nom", null, "12 rue de la Paix", null, "06000", "Nice", null, null);
        when(parkingRepository.findByPublicId("uuid-1")).thenReturn(Optional.of(existing));
        when(parkingRepository.save(any(Parking.class))).thenReturn(existing);

        // when
        final ParkingResponse response = parkingService.update("uuid-1", request);

        // then
        assertThat(response.name()).isEqualTo("Nouveau nom");
        verify(auditService).record(argThat(e -> "ENTITY_UPDATED".equals(e.eventType())));
    }

    @Test
    @DisplayName("update — lève ResourceNotFoundException si le parking est absent")
    void update_shouldThrowResourceNotFound_whenParkingNotFound() {
        // given
        when(parkingRepository.findByPublicId("unknown")).thenReturn(Optional.empty());
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P001", "Nom", null, null, null, null, null, null, null);

        // when / then
        assertThatThrownBy(() -> parkingService.update("unknown", request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("update — lève BusinessConflictException si le nouveau code existe sur un autre parking")
    void update_shouldThrowBusinessConflict_whenNewCodeExistsOnOtherParking() {
        // given
        final Parking existing = buildSavedParking(1L, "uuid-1", "P001");
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P002", "Nom", null, null, null, null, null, null, null);
        when(parkingRepository.findByPublicId("uuid-1")).thenReturn(Optional.of(existing));
        when(parkingRepository.existsByCodeAndPublicIdNot("P002", "uuid-1")).thenReturn(true);

        // when / then
        assertThatThrownBy(() -> parkingService.update("uuid-1", request))
                .isInstanceOf(BusinessConflictException.class);
    }

    @Test
    @DisplayName("update — ne contrôle pas le conflit si le code est inchangé")
    void update_shouldSkipConflictCheck_whenCodeIsUnchanged() {
        // given
        final Parking existing = buildSavedParking(1L, "uuid-1", "P001");
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P001", "Nouveau nom", null, null, null, null, null, null, null);
        when(parkingRepository.findByPublicId("uuid-1")).thenReturn(Optional.of(existing));
        when(parkingRepository.save(any())).thenReturn(existing);

        // when
        parkingService.update("uuid-1", request);

        // then — existsByCodeAndPublicIdNot ne doit pas être appelé
        verify(parkingRepository, never()).existsByCodeAndPublicIdNot(any(), any());
    }

    // -------------------------------------------------------------------------
    // deactivate
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("deactivate — désactive logiquement le parking et émet STATUS_CHANGED")
    void deactivate_shouldSetActiveFalseAndEmitAuditEvent() {
        // given
        final Parking parking = buildSavedParking(1L, "uuid-1", "P001");
        when(parkingRepository.findByPublicId("uuid-1")).thenReturn(Optional.of(parking));
        when(parkingRepository.save(any())).thenReturn(parking);

        // when
        parkingService.deactivate("uuid-1");

        // then
        assertThat(parking.isActive()).isFalse();
        verify(auditService).record(argThat(e ->
                "STATUS_CHANGED".equals(e.eventType()) && "DEACTIVATE".equals(e.action())));
    }

    @Test
    @DisplayName("deactivate — lève ResourceNotFoundException si le parking est absent")
    void deactivate_shouldThrowResourceNotFound_whenParkingNotFound() {
        // given
        when(parkingRepository.findByPublicId("unknown")).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> parkingService.deactivate("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // Utilitaires de test
    // -------------------------------------------------------------------------

    /**
     * Construit un Parking avec un identifiant technique fixé par réflexion
     * (l'id est normalement géré par JPA via AUTO_INCREMENT).
     */
    private static Parking buildSavedParking(final Long id, final String publicId, final String code) {
        final Parking parking = Parking.create(publicId, code, "Test Parking", null,
                null, null, null, null, "FR", "Europe/Paris");
        setId(parking, id);
        return parking;
    }

    private static void setId(final Parking parking, final Long id) {
        try {
            final Field field = Parking.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(parking, id);
        } catch (final NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException("Impossible de définir l'id du parking en test", e);
        }
    }
}


