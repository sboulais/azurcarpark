package com.azurcarpark.demo.common.error;

import com.azurcarpark.demo.common.error.exception.BusinessConflictException;
import com.azurcarpark.demo.common.error.exception.FunctionalValidationException;
import com.azurcarpark.demo.common.error.exception.ResourceNotFoundException;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitaires du {@link GlobalExceptionHandler} via MockMvc en mode standalone.
 * <p>
 * Aucune dépendance au contexte Spring Boot — pure couche MVC.
 * Les tests résident dans le même module ({@code azurcarpark-common}) que la classe testée.
 */
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // -------------------------------------------------------------------------
    // Contrôleur de test — expose un endpoint par scénario d'erreur
    // -------------------------------------------------------------------------

    @RestController
    static class TestController {

        @GetMapping("/test/not-found")
        String notFound() {
            throw new ResourceNotFoundException(ErrorCode.PARKING_NOT_FOUND, "Parking introuvable.");
        }

        @GetMapping("/test/conflict")
        String conflict() {
            throw new BusinessConflictException(
                    ErrorCode.PARKING_CODE_ALREADY_EXISTS, "Un parking avec ce code existe déjà.");
        }

        @GetMapping("/test/functional-validation")
        String functionalValidation() {
            throw new FunctionalValidationException(
                    ErrorCode.VALIDATION_ERROR, "Le code fourni est invalide.");
        }

        @GetMapping("/test/technical")
        String technical() {
            throw new TechnicalException(ErrorCode.INTERNAL_ERROR, "Connexion à la base de données perdue.");
        }

        @GetMapping("/test/unexpected")
        String unexpected() {
            throw new IllegalStateException("Erreur inattendue.");
        }

        @GetMapping("/test/forbidden")
        String forbidden() {
            throw new AccessDeniedException("Accès interdit.");
        }

        @PostMapping("/test/validation")
        String validation(@Valid @RequestBody CreateRequest body) {
            return body.name();
        }

        record CreateRequest(@NotBlank String name, @NotBlank String code) {
        }
    }

    // -------------------------------------------------------------------------
    // Tests — 404 Not Found
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Ressource introuvable → 404 avec code PARKING_NOT_FOUND")
    void whenResourceNotFound_thenReturns404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PARKING_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Parking introuvable."))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.details").isArray());
    }

    // -------------------------------------------------------------------------
    // Tests — 409 Conflict
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Conflit métier → 409 avec code PARKING_CODE_ALREADY_EXISTS")
    void whenBusinessConflict_thenReturns409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("PARKING_CODE_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").value("Un parking avec ce code existe déjà."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    // -------------------------------------------------------------------------
    // Tests — 400 Bad Request (validation fonctionnelle)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Erreur de validation fonctionnelle → 400 avec code VALIDATION_ERROR")
    void whenFunctionalValidation_thenReturns400() throws Exception {
        mockMvc.perform(get("/test/functional-validation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Le code fourni est invalide."));
    }

    @Test
    @DisplayName("Corps de requête invalide (@Valid) → 400 avec détails par champ")
    void whenMethodArgumentNotValid_thenReturns400WithFieldDetails() throws Exception {
        final String bodyVide = """
                {"name": "", "code": ""}
                """;

        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyVide))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("La requête est invalide."))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()").value(2));
    }

    // -------------------------------------------------------------------------
    // Tests — 403 Forbidden
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Accès refusé → 403 avec code ACCESS_DENIED, sans détail sensible")
    void whenAccessDenied_thenReturns403() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("Accès refusé."));
    }

    // -------------------------------------------------------------------------
    // Tests — 500 Internal Server Error
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Erreur technique (TechnicalException) → 500 sans exposition du détail interne")
    void whenTechnicalException_thenReturns500WithSafeMessage() throws Exception {
        mockMvc.perform(get("/test/technical"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Une erreur technique est survenue."));
    }

    @Test
    @DisplayName("Erreur inattendue (fallback) → 500 sans stacktrace exposée")
    void whenUnexpectedException_thenReturns500WithSafeMessage() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Une erreur technique est survenue."));
    }
}





