package com.azurcarpark.demo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration explicite de l'ObjectMapper Jackson pour l'application AzurCarPark.
 *
 * <p>Fournit un ObjectMapper correctement configuré pour :
 * <ul>
 *   <li>sérialiser les {@code Instant} en ISO-8601 (requis par {@code ApiErrorResponse}) ;</li>
 *   <li>être injectable dans les composants de sécurité ({@code RestAuthenticationEntryPoint},
 *       {@code RestAccessDeniedHandler}).</li>
 * </ul>
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}

