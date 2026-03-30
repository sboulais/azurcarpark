package com.azurcarpark.demo.referentiel.controller;

import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.GlobalExceptionHandler;
import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.referentiel.model.dto.CreateParkingRequest;
import com.azurcarpark.demo.referentiel.model.dto.ParkingResponse;
import com.azurcarpark.demo.referentiel.model.dto.UpdateParkingRequest;
import com.azurcarpark.demo.referentiel.service.ParkingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitaires de {@link ParkingController}.
 *
 * <p>MockMvc en mode <em>standalone</em> (sans {@code @SpringBootTest}, sans base de données).
 * Le {@link GlobalExceptionHandler} est injecté comme ControllerAdvice pour tester
 * les réponses d'erreur conformes au contrat P1.003 ({@code ApiErrorResponse}).
 *
 * <p>Modèle issu de {@code GlobalExceptionHandlerTest} dans {@code azurcarpark-common}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ParkingController — tests unitaires")
class ParkingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ParkingService parkingService;

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @BeforeEach
    void setUp() {
        final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ParkingController(parkingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/parkings
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/v1/parkings — 201 Created avec l'en-tête Location")
    void create_shouldReturn201WithLocation_whenRequestIsValid() throws Exception {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P001", "Parking Nice Centre", null, null, null, null, null, null, null);
        final ParkingResponse response = buildParkingResponse("uuid-1", "P001", "Parking Nice Centre");
        when(parkingService.create(any(CreateParkingRequest.class))).thenReturn(response);

        // when / then
        mockMvc.perform(post("/api/v1/parkings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("uuid-1"))
                .andExpect(jsonPath("$.code").value("P001"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(header().exists("Location"));
    }

    @Test
    @DisplayName("POST /api/v1/parkings — 400 Bad Request si code manquant")
    void create_shouldReturn400_whenCodeIsBlank() throws Exception {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "", "Parking", null, null, null, null, null, null, null);

        // when / then
        mockMvc.perform(post("/api/v1/parkings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /api/v1/parkings — 400 Bad Request si nom manquant")
    void create_shouldReturn400_whenNameIsBlank() throws Exception {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P001", "  ", null, null, null, null, null, null, null);

        // when / then
        mockMvc.perform(post("/api/v1/parkings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/parkings — 409 Conflict si code déjà existant")
    void create_shouldReturn409_whenCodeAlreadyExists() throws Exception {
        // given
        final CreateParkingRequest request = new CreateParkingRequest(
                "P001", "Parking", null, null, null, null, null, null, null);
        when(parkingService.create(any())).thenThrow(
                new BusinessConflictException(ErrorCode.PARKING_CODE_ALREADY_EXISTS, "Code déjà utilisé."));

        // when / then
        mockMvc.perform(post("/api/v1/parkings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARKING_CODE_ALREADY_EXISTS"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/parkings
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("GET /api/v1/parkings — 200 OK avec une page de parkings")
    void findAll_shouldReturn200_withPagedParkings() throws Exception {
        // given
        final ParkingResponse response = buildParkingResponse("uuid-1", "P001", "Parking Nice");
        when(parkingService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1));

        // when / then
        mockMvc.perform(get("/api/v1/parkings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].publicId").value("uuid-1"))
                .andExpect(jsonPath("$.content[0].code").value("P001"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/parkings/{publicId}
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("GET /api/v1/parkings/{publicId} — 200 OK quand le parking existe")
    void findByPublicId_shouldReturn200_whenFound() throws Exception {
        // given
        final ParkingResponse response = buildParkingResponse("uuid-1", "P001", "Parking Nice");
        when(parkingService.findByPublicId("uuid-1")).thenReturn(response);

        // when / then
        mockMvc.perform(get("/api/v1/parkings/uuid-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("uuid-1"))
                .andExpect(jsonPath("$.code").value("P001"));
    }

    @Test
    @DisplayName("GET /api/v1/parkings/{publicId} — 404 Not Found si absent")
    void findByPublicId_shouldReturn404_whenNotFound() throws Exception {
        // given
        when(parkingService.findByPublicId("unknown")).thenThrow(
                new ResourceNotFoundException(ErrorCode.PARKING_NOT_FOUND, "Parking introuvable."));

        // when / then
        mockMvc.perform(get("/api/v1/parkings/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PARKING_NOT_FOUND"));
    }

    // -------------------------------------------------------------------------
    // PUT /api/v1/parkings/{publicId}
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("PUT /api/v1/parkings/{publicId} — 200 OK avec le parking mis à jour")
    void update_shouldReturn200_whenValid() throws Exception {
        // given
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P001", "Nouveau nom", null, null, null, null, null, null, null);
        final ParkingResponse response = buildParkingResponse("uuid-1", "P001", "Nouveau nom");
        when(parkingService.update(eq("uuid-1"), any(UpdateParkingRequest.class))).thenReturn(response);

        // when / then
        mockMvc.perform(put("/api/v1/parkings/uuid-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nouveau nom"));
    }

    @Test
    @DisplayName("PUT /api/v1/parkings/{publicId} — 400 Bad Request si code manquant")
    void update_shouldReturn400_whenCodeIsBlank() throws Exception {
        // given
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "", "Nom", null, null, null, null, null, null, null);

        // when / then
        mockMvc.perform(put("/api/v1/parkings/uuid-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/v1/parkings/{publicId} — 409 Conflict si code en doublon")
    void update_shouldReturn409_whenCodeConflict() throws Exception {
        // given
        final UpdateParkingRequest request = new UpdateParkingRequest(
                "P002", "Nom", null, null, null, null, null, null, null);
        when(parkingService.update(eq("uuid-1"), any())).thenThrow(
                new BusinessConflictException(ErrorCode.PARKING_CODE_ALREADY_EXISTS, "Code déjà utilisé."));

        // when / then
        mockMvc.perform(put("/api/v1/parkings/uuid-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    // -------------------------------------------------------------------------
    // DELETE /api/v1/parkings/{publicId}
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("DELETE /api/v1/parkings/{publicId} — 204 No Content si désactivation réussie")
    void deactivate_shouldReturn204_whenFound() throws Exception {
        // given
        doNothing().when(parkingService).deactivate("uuid-1");

        // when / then
        mockMvc.perform(delete("/api/v1/parkings/uuid-1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/v1/parkings/{publicId} — 404 Not Found si parking absent")
    void deactivate_shouldReturn404_whenNotFound() throws Exception {
        // given
        doThrow(new ResourceNotFoundException(ErrorCode.PARKING_NOT_FOUND, "Parking introuvable."))
                .when(parkingService).deactivate("unknown");

        // when / then
        mockMvc.perform(delete("/api/v1/parkings/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PARKING_NOT_FOUND"));
    }

    // -------------------------------------------------------------------------
    // Utilitaire de test
    // -------------------------------------------------------------------------

    private static ParkingResponse buildParkingResponse(
            final String publicId, final String code, final String name) {
        return new ParkingResponse(publicId, code, name, null, null, null, null, null,
                "FR", "Europe/Paris", true, Instant.now(), Instant.now(), "system", "system");
    }
}



