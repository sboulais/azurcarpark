package com.azurcarpark.demo.integration.web;

import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.GlobalExceptionHandler;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.model.MaintenanceIncidentStatus;
import com.azurcarpark.demo.integration.model.PartnerSyncStatus;
import com.azurcarpark.demo.integration.service.MaintenanceIncidentDeclarationService;
import com.azurcarpark.demo.integration.web.dto.DeclareMaintenanceIncidentRequest;
import com.azurcarpark.demo.integration.web.dto.MaintenanceIncidentResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitaires de {@link MaintenanceIncidentController}.
 *
 * <p>MockMvc en mode <em>standalone</em> (sans {@code @SpringBootTest}, sans base de données).
 * Le {@link GlobalExceptionHandler} est injecté comme ControllerAdvice pour tester
 * les réponses d'erreur conformes au contrat P1.003 ({@code ApiErrorResponse}).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MaintenanceIncidentController — tests unitaires")
class MaintenanceIncidentControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MaintenanceIncidentDeclarationService declarationService;

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @BeforeEach
    void setUp() {
        final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new MaintenanceIncidentController(declarationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/maintenance-incidents — nominal
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 201 Created avec Location et corps complet")
    void declare_shouldReturn201WithLocation_whenRequestIsValid() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        final MaintenanceIncidentResponse response = buildResponse(
                "inc-uuid-001", PartnerSyncStatus.SENT, "AAM-2026-001");
        when(declarationService.declare(any(DeclareMaintenanceIncidentRequest.class)))
                .thenReturn(response);

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.publicId").value("inc-uuid-001"))
                .andExpect(jsonPath("$.incidentStatus").value("DECLARED"))
                .andExpect(jsonPath("$.partnerSyncStatus").value("SENT"))
                .andExpect(jsonPath("$.partnerRequestId").value("AAM-2026-001"))
                .andExpect(jsonPath("$.partnerCode").value("AAM"));
    }

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 201 Created même si transmission FAILED")
    void declare_shouldReturn201_whenTransmissionFailed() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        final MaintenanceIncidentResponse response = buildResponse(
                "inc-uuid-002", PartnerSyncStatus.FAILED, null);
        when(declarationService.declare(any(DeclareMaintenanceIncidentRequest.class)))
                .thenReturn(response);

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("inc-uuid-002"))
                .andExpect(jsonPath("$.partnerSyncStatus").value("FAILED"));
    }

    // -------------------------------------------------------------------------
    // Validation — 400 Bad Request
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 400 si equipmentCode manquant")
    void declare_shouldReturn400_whenEquipmentCodeIsBlank() throws Exception {
        // given — equipmentCode vide
        final String body = objectMapper.writeValueAsString(
                new DeclareMaintenanceIncidentRequest(
                        "uuid-site", "SITE-A", "",
                        MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                        MaintenanceSeverity.HIGH, null));

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 400 si incidentType null")
    void declare_shouldReturn400_whenIncidentTypeIsNull() throws Exception {
        // given — incidentType absent (null)
        final String body = "{\"parkingSitePublicId\":\"uuid-site\","
                + "\"parkingSiteCode\":\"SITE-A\","
                + "\"equipmentCode\":\"BARRIER-001\","
                + "\"severity\":\"HIGH\"}";

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 400 si parkingSitePublicId manquant")
    void declare_shouldReturn400_whenParkingSitePublicIdIsBlank() throws Exception {
        // given
        final String body = objectMapper.writeValueAsString(
                new DeclareMaintenanceIncidentRequest(
                        "", "SITE-A", "BARRIER-001",
                        MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                        MaintenanceSeverity.HIGH, null));

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------------------
    // Doublon — 409 Conflict
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/maintenance-incidents — 409 Conflict si doublon ouvert")
    void declare_shouldReturn409_whenDuplicateOpenExists() throws Exception {
        // given
        final DeclareMaintenanceIncidentRequest request = buildRequest();
        when(declarationService.declare(any())).thenThrow(
                new BusinessConflictException(
                        ErrorCode.MAINTENANCE_INCIDENT_DUPLICATE_OPEN,
                        "Un incident ouvert existe déjà pour cet équipement."));

        // when / then
        mockMvc.perform(post("/api/v1/maintenance-incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MAINTENANCE_INCIDENT_DUPLICATE_OPEN"));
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

    private static MaintenanceIncidentResponse buildResponse(
            final String publicId,
            final PartnerSyncStatus syncStatus,
            final String partnerRequestId) {
        return new MaintenanceIncidentResponse(
                publicId,
                "uuid-site-001",
                "SITE-A",
                "BARRIER-001",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                MaintenanceIncidentStatus.DECLARED,
                "La barrière reste bloquée en position ouverte.",
                "manager",
                Instant.now(),
                "AAM",
                syncStatus,
                partnerRequestId,
                Instant.now(),
                Instant.now(),
                Instant.now(),
                "manager",
                "manager"
        );
    }
}

