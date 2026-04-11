package com.azurcarpark.demo.integration.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.service.AuditService;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import com.azurcarpark.demo.integration.api.PartnerMaintenancePort;
import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import com.azurcarpark.demo.integration.model.MaintenanceIncident;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;
import com.azurcarpark.demo.integration.repository.MaintenanceIncidentRepository;
import com.azurcarpark.demo.integration.web.dto.DeclareMaintenanceIncidentRequest;
import com.azurcarpark.demo.integration.web.dto.MaintenanceIncidentResponse;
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
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de {@link MaintenanceIncidentDeclarationService}.
 *
 * <p>MockitoExtension uniquement — pas de contexte Spring Boot, pas de base de données.
 * Le contexte de sécurité est simulé via {@link SecurityContextHolder}.
 *
 * <p>{@code LENIENT} : les stubs SecurityContext déclarés dans {@code @BeforeEach}
 * ne sont pas tous utilisés pour chaque test.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("MaintenanceIncidentDeclarationService — tests unitaires")
class MaintenanceIncidentDeclarationServiceTest {

    @Mock
    private MaintenanceIncidentRepository repository;

    @Mock
    private PartnerMaintenancePort partnerPort;

    @Mock
    private PartnerAssignmentPolicy assignmentPolicy;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private MaintenanceIncidentDeclarationService service;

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
    // Cas nominal — transmission réussie
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("declare — succès : incident créé avec SENT et partnerRequestId valorisé")
    void declare_shouldReturnSentIncident_whenTransmissionSucceeds() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenReturn(new MaintenanceRequestResult("AAM-2026-001", null, null));

        // when
        final MaintenanceIncidentResponse response = service.declare(request);

        // then
        assertThat(response.publicId()).isNotBlank();
        assertThat(response.partnerSyncStatus()).isEqualTo(PartnerSyncStatus.SENT);
        assertThat(response.partnerRequestId()).isEqualTo("AAM-2026-001");
        assertThat(response.partnerCode()).isEqualTo("AAM");
        assertThat(response.incidentStatus()).isEqualTo(MaintenanceIncidentStatus.DECLARED);
        verify(repository, times(2)).save(any(MaintenanceIncident.class));
    }

    @Test
    @DisplayName("declare — émet ENTITY_CREATED puis PARTNER_SYNC SUCCESS")
    void declare_shouldEmitTwoAuditEvents_whenNominal() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenReturn(new MaintenanceRequestResult("AAM-2026-001", null, null));
        final ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);

        // when
        service.declare(request);

        // then
        verify(auditService, times(2)).record(captor.capture());
        final List<AuditEvent> events = captor.getAllValues();
        assertThat(events.get(0).eventType()).isEqualTo("ENTITY_CREATED");
        assertThat(events.get(0).domain()).isEqualTo("INTEGRATION");
        assertThat(events.get(0).entityType()).isEqualTo("MAINTENANCE_INCIDENT");
        assertThat(events.get(0).outcome()).isEqualTo("SUCCESS");
        assertThat(events.get(1).eventType()).isEqualTo("PARTNER_SYNC");
        assertThat(events.get(1).action()).isEqualTo("TRANSMIT");
        assertThat(events.get(1).outcome()).isEqualTo("SUCCESS");
        assertThat(events.get(1).performedBy()).isEqualTo("manager");
    }

    @Test
    @DisplayName("declare — affecte le bon prestataire via la politique d'affectation")
    void declare_shouldUseAssignmentPolicy_forPartnerCode() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner("SITE-A", "BARRIER-001")).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenReturn(new MaintenanceRequestResult("AAM-001", null, null));

        // when
        final MaintenanceIncidentResponse response = service.declare(request);

        // then
        verify(assignmentPolicy).assignPartner("SITE-A", "BARRIER-001");
        assertThat(response.partnerCode()).isEqualTo("AAM");
    }

    // -------------------------------------------------------------------------
    // Doublon ouvert
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("declare — lève BusinessConflictException si un incident ouvert existe déjà")
    void declare_shouldThrowBusinessConflict_whenDuplicateOpenExists() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        final MaintenanceIncident existing = MaintenanceIncident.create(
                "existing-uuid", "uuid-site", "SITE-A",
                "BARRIER-001", MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH, null, "manager", Instant.now());
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of(existing));

        // when / then
        assertThatThrownBy(() -> service.declare(request))
                .isInstanceOf(BusinessConflictException.class)
                .satisfies(ex -> assertThat(((BusinessConflictException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.MAINTENANCE_INCIDENT_DUPLICATE_OPEN));

        verify(repository, never()).save(any());
        verify(auditService, never()).record(any());
        verify(partnerPort, never()).createMaintenanceRequest(any());
    }

    // -------------------------------------------------------------------------
    // Échec de transmission — PartnerMaintenanceFault
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("declare — incident conservé avec FAILED si PartnerMaintenanceFault levée")
    void declare_shouldKeepIncidentWithFailed_whenPartnerFaultOccurs() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenThrow(new PartnerMaintenanceFault("SERVICE_UNAVAILABLE", "Service indisponible"));

        // when — aucune exception ne doit être propagée
        final MaintenanceIncidentResponse response = service.declare(request);

        // then
        assertThat(response.partnerSyncStatus()).isEqualTo(PartnerSyncStatus.FAILED);
        assertThat(response.partnerRequestId()).isNull();
        // 2 save : création + marquage FAILED
        verify(repository, times(2)).save(any(MaintenanceIncident.class));
    }

    @Test
    @DisplayName("declare — incident conservé avec FAILED si TechnicalException levée")
    void declare_shouldKeepIncidentWithFailed_whenTechnicalExceptionOccurs() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenThrow(new TechnicalException(ErrorCode.PARTNER_SOAP_ERROR, "Timeout réseau"));

        // when — aucune exception ne doit être propagée
        final MaintenanceIncidentResponse response = service.declare(request);

        // then
        assertThat(response.partnerSyncStatus()).isEqualTo(PartnerSyncStatus.FAILED);
        verify(repository, times(2)).save(any(MaintenanceIncident.class));
    }

    @Test
    @DisplayName("declare — émet PARTNER_SYNC FAILURE si la transmission échoue")
    void declare_shouldEmitFailureAuditEvent_whenTransmissionFails() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenThrow(new PartnerMaintenanceFault("TECHNICAL_ERROR", "Erreur interne"));
        final ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);

        // when
        service.declare(request);

        // then
        verify(auditService, times(2)).record(captor.capture());
        final AuditEvent syncEvent = captor.getAllValues().get(1);
        assertThat(syncEvent.eventType()).isEqualTo("PARTNER_SYNC");
        assertThat(syncEvent.outcome()).isEqualTo("FAILURE");
    }

    @Test
    @DisplayName("declare — la suppression physique n'est jamais appelée")
    void declare_shouldNeverCallPhysicalDelete() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(repository.findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(
                any(), any(), any())).thenReturn(List.of());
        when(assignmentPolicy.assignPartner(any(), any())).thenReturn("AAM");
        when(repository.save(any(MaintenanceIncident.class))).thenAnswer(inv -> {
            final MaintenanceIncident i = inv.getArgument(0);
            setId(i, 1L);
            return i;
        });
        when(partnerPort.createMaintenanceRequest(any()))
                .thenReturn(new MaintenanceRequestResult("AAM-001", null, null));

        // when
        service.declare(request);

        // then
        verify(repository, never()).delete(any(MaintenanceIncident.class));
        verify(repository, never()).deleteById(any());
    }

    // -------------------------------------------------------------------------
    // Utilitaires de test
    // -------------------------------------------------------------------------

    private static DeclareMaintenanceIncidentRequest buildRequest() {
        return new DeclareMaintenanceIncidentRequest(
                "uuid-site-001",
                "SITE-A",
                "BARRIER-001",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                "La barrière reste bloquée en position ouverte."
        );
    }

    /**
     * Fixe l'identifiant technique d'un incident par réflexion
     * (l'id est normalement géré par JPA via AUTO_INCREMENT).
     */
    private static void setId(final MaintenanceIncident incident, final Long id) {
        try {
            final Field field = MaintenanceIncident.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(incident, id);
        } catch (final NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException("Impossible de définir l'id de l'incident en test", e);
        }
    }
}

