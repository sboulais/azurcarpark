package com.azurcarpark.demo.common.audit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Active Spring Data JPA Auditing pour l'application AzurCarPark.
 *
 * <p>Délègue la résolution de l'auditeur courant (utilisateur authentifié ou {@code "system"})
 * à {@link com.azurcarpark.demo.common.audit.support.AuditorAwareImpl}.
 *
 * <p>Cette configuration est chargée automatiquement par le scan Spring Boot
 * ({@code com.azurcarpark.demo.*}) lorsque JPA est disponible sur le classpath.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")
public class JpaAuditingConfig {
}

