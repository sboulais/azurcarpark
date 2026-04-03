package com.azurcarpark.demo.referentiel.controller;

import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.GlobalExceptionHandler;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingSiteRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingSiteResponse;
import com.azurcarpark.demo.referentiel.service.ParkingSiteService;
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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitaires de {@link ParkingSiteController}.
 *
 * <p>MockMvc en mode <em>standalone</em> (sans {@code @SpringBootTest}, sans base de données).
 * Le {@link GlobalExceptionHandler} est injecté comme ControllerAdvice pour tester
 * les réponses d'erreur conformes au contrat P1.003 ({@code ApiErrorResponse}).
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ParkingSiteController — tests unitaires")
class ParkingSiteControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ParkingSiteService parkingSiteService;

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @BeforeEach
    void setUp() {
        final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ParkingSiteController(parkingSiteService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/parking-sites
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/parking-sites — 201 Created avec l'en-tête Location")
    void create_shouldReturn201WithLocation_whenRequestIsValid() throws Exception {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-A", "Site Alpha");
        final ParkingSiteResponse response = buildSiteResponse("uuid-001", "SITE-A", "Site Alpha");
        when(parkingSiteService.create(any(CreateParkingSiteRequest.class))).thenReturn(response);

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("uuid-001"))
                .andExpect(jsonPath("$.code").value("SITE-A"))
                .andExpect(jsonPath("$.name").value("Site Alpha"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(header().exists("Location"));
    }

    @Test
    @DisplayName("POST /api/v1/parking-sites — 400 Bad Request si code manquant")
    void create_shouldReturn400_whenCodeIsBlank() throws Exception {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("", "Site Alpha");

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/v1/parking-sites — 400 Bad Request si nom manquant")
    void create_shouldReturn400_whenNameIsBlank() throws Exception {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-A", "  ");

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/parking-sites — 409 Conflict si code déjà existant")
    void create_shouldReturn409_whenCodeAlreadyExists() throws Exception {
        // given
        final CreateParkingSiteRequest request = new CreateParkingSiteRequest("SITE-A", "Site Alpha");
        when(parkingSiteService.create(any())).thenThrow(
                new BusinessConflictException(
                        ErrorCode.PARKING_SITE_CODE_ALREADY_EXISTS, "Code déjà utilisé."));

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARKING_SITE_CODE_ALREADY_EXISTS"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/parking-sites/{publicId}
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("GET /api/v1/parking-sites/{publicId} — 200 OK quand le site existe")
    void findByPublicId_shouldReturn200_whenFound() throws Exception {
        // given
        final ParkingSiteResponse response = buildSiteResponse("uuid-001", "SITE-A", "Site Alpha");
        when(parkingSiteService.findByPublicId("uuid-001")).thenReturn(response);

        // when / then
        mockMvc.perform(get("/api/v1/parking-sites/uuid-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("uuid-001"))
                .andExpect(jsonPath("$.code").value("SITE-A"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("GET /api/v1/parking-sites/{publicId} — 404 Not Found si absent")
    void findByPublicId_shouldReturn404_whenNotFound() throws Exception {
        // given
        when(parkingSiteService.findByPublicId("unknown")).thenThrow(
                new ResourceNotFoundException(
                        ErrorCode.PARKING_SITE_NOT_FOUND, "Site introuvable."));

        // when / then
        mockMvc.perform(get("/api/v1/parking-sites/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PARKING_SITE_NOT_FOUND"));
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/parking-sites/{publicId}/deactivate
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/parking-sites/{publicId}/deactivate — 204 No Content si succès")
    void deactivate_shouldReturn204_whenFound() throws Exception {
        // given
        doNothing().when(parkingSiteService).deactivate("uuid-001");

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites/uuid-001/deactivate"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/v1/parking-sites/{publicId}/deactivate — 404 Not Found si site absent")
    void deactivate_shouldReturn404_whenNotFound() throws Exception {
        // given
        doThrow(new ResourceNotFoundException(
                ErrorCode.PARKING_SITE_NOT_FOUND, "Site introuvable."))
                .when(parkingSiteService).deactivate("unknown");

        // when / then
        mockMvc.perform(post("/api/v1/parking-sites/unknown/deactivate"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PARKING_SITE_NOT_FOUND"));
    }

    // -------------------------------------------------------------------------
    // Utilitaire de test
    // -------------------------------------------------------------------------

    private static ParkingSiteResponse buildSiteResponse(
            final String publicId, final String code, final String name) {
        return new ParkingSiteResponse(
                publicId, code, name, true,
                Instant.now(), Instant.now(), "system", "system");
    }
}

