package com.azurcarpark.demo.securite.config;

import com.azurcarpark.demo.securite.auth.DemoUserDetailsService;
import com.azurcarpark.demo.securite.auth.SecurityUsersConfig;
import com.azurcarpark.demo.securite.handler.RestAccessDeniedHandler;
import com.azurcarpark.demo.securite.handler.RestAuthenticationEntryPoint;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de sécurité pour {@link SecurityConfig}.
 *
 * <p>Contexte Spring MVC minimal sans {@code @SpringBootApplication} ni base de données.
 *
 * <p>Stratégie de test :
 * <ul>
 *   <li>{@code httpBasic()} — pour vérifier que l'authentification HTTP Basic fonctionne
 *       (credentials valides / invalides) ;</li>
 *   <li>{@code @WithMockUser} — pour vérifier les règles d'autorisation par rôle,
 *       en injectant directement un contexte de sécurité pré-authentifié.</li>
 * </ul>
 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = SecurityConfigTest.MinimalWebConfig.class)
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext wac;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(wac)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    // -------------------------------------------------------------------------
    // Configuration minimale du contexte de test
    // -------------------------------------------------------------------------

    /**
     * Configuration Spring MVC + Security minimaliste pour les tests.
     * Fournit uniquement les beans nécessaires à la vérification des règles de sécurité.
     */
    @Configuration
    @EnableWebMvc
    @Import({
            SecurityConfig.class,
            SecurityUsersConfig.class,
            DemoUserDetailsService.class,
            RestAuthenticationEntryPoint.class,
            RestAccessDeniedHandler.class
    })
    static class MinimalWebConfig {

        /** ObjectMapper configuré pour sérialiser les {@code Instant} en ISO-8601. */
        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper()
                    .registerModule(new JavaTimeModule())
                    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        }

        /** Contrôleur de sonde exposant les endpoints utilisés dans les tests. */
        @Bean
        ProbeController probeController() {
            return new ProbeController();
        }
    }

    /**
     * Contrôleur de sonde exposant un endpoint REST protégé et un endpoint public.
     */
    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/test")
        ResponseEntity<String> getTest() {
            return ResponseEntity.ok("ok");
        }

        @PostMapping("/api/v1/test")
        ResponseEntity<String> postTest() {
            return ResponseEntity.status(201).body("created");
        }

        @GetMapping("/actuator/health")
        ResponseEntity<String> health() {
            return ResponseEntity.ok("UP");
        }
    }

    // -------------------------------------------------------------------------
    // Tests — authentification HTTP Basic (credentials testés réellement)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Accès anonyme à un endpoint protégé → 401 avec payload JSON standard")
    void whenAnonymousAccessProtectedEndpoint_thenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/test"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/test"));
    }

    @Test
    @DisplayName("Identifiants incorrects → 401")
    void whenBadCredentials_thenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/test")
                        .with(httpBasic("admin", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Credentials admin valides sur POST → 201 (authentification HTTP Basic OK)")
    void whenAdminWithValidCredentialsPosts_thenReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/test")
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Deux appels POST consécutifs avec les mêmes credentials → 201 à chaque fois (régression eraseCredentials)")
    void whenSameCredentialsUsedTwiceConsecutively_thenBothReturn201() throws Exception {
        // Premier appel — doit réussir
        mockMvc.perform(post("/api/v1/test")
                        .with(httpBasic("manager", "manager123")))
                .andExpect(status().isCreated());

        // Deuxième appel avec les mêmes credentials — sans la copie défensive dans
        // DemoUserDetailsService, eraseCredentials() aurait annulé le mot de passe
        // en cache et ce second appel retournerait 401.
        mockMvc.perform(post("/api/v1/test")
                        .with(httpBasic("manager", "manager123")))
                .andExpect(status().isCreated());
    }

    // -------------------------------------------------------------------------
    // Tests — règles d'autorisation (@WithMockUser : contexte pré-authentifié)
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "READONLY")
    @DisplayName("Rôle READONLY sur GET (lecture) → 200")
    void whenReadonlyRoleGets_thenReturns200() throws Exception {
        mockMvc.perform(get("/api/v1/test"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    @DisplayName("Rôle MANAGER sur GET (lecture) → 200")
    void whenManagerRoleGets_thenReturns200() throws Exception {
        mockMvc.perform(get("/api/v1/test"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    @DisplayName("Rôle MANAGER sur POST (écriture) → 201")
    void whenManagerRolePosts_thenReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/test"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Rôle ADMIN sur POST (écriture) → 201")
    void whenAdminRolePosts_thenReturns201() throws Exception {
        mockMvc.perform(post("/api/v1/test"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "READONLY")
    @DisplayName("Rôle READONLY sur POST (écriture interdite) → 403 avec payload JSON standard")
    void whenReadonlyRolePostsToProtectedEndpoint_thenReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/test"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.path").value("/api/v1/test"));
    }

    // -------------------------------------------------------------------------
    // Tests — Endpoint public
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Endpoint public /actuator/health sans authentification → 200")
    void whenAnonymousAccessHealthEndpoint_thenReturns200() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}

