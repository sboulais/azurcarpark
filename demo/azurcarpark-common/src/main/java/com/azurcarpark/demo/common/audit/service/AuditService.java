package com.azurcarpark.demo.common.audit.service;

import com.azurcarpark.demo.common.audit.model.AuditEvent;
import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service centralisé d'audit fonctionnel pour AzurCarPark.
 *
 * <p>Reçoit un {@link AuditEvent}, résout le {@code correlationId} si absent,
 * et produit une trace structurée exploitable dans les outils de log et supervision.
 *
 * <p>Format de log produit :
 * <pre>
 * AUDIT_EVENT=&lt;type&gt; domain=&lt;domain&gt; entityType=&lt;entity&gt; entityId=&lt;id&gt;
 *   entityPublicId=&lt;publicId&gt; action=&lt;action&gt; user=&lt;user&gt;
 *   outcome=&lt;outcome&gt; correlationId=&lt;id&gt; message="&lt;message&gt;"
 * </pre>
 *
 * <p>Exemple :
 * <pre>
 * AUDIT_EVENT=ENTITY_CREATED domain=REFERENTIEL entityType=PARKING entityId=1
 *   entityPublicId=PK-001 action=CREATE user=manager
 *   outcome=SUCCESS correlationId=abc123 message="Création d'un parking"
 * </pre>
 *
 * <p>Dans la V1, le service produit uniquement un log structuré.
 * Il est conçu pour évoluer vers une persistance dédiée ou une externalisation.
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    /**
     * Enregistre un événement d'audit fonctionnel.
     *
     * <p>Le {@code correlationId} est résolu dans l'ordre suivant :
     * <ol>
     *   <li>valeur portée par l'événement lui-même ;</li>
     *   <li>valeur présente dans le {@link CorrelationIdHolder} (thread courant) ;</li>
     *   <li>valeur de repli {@code "N/A"}.</li>
     * </ol>
     *
     * @param event l'événement à auditer (ne doit pas être {@code null})
     */
    public void record(final AuditEvent event) {
        final String correlationId = resolveCorrelationId(event);
        log.info(
                "AUDIT_EVENT={} domain={} entityType={} entityId={} entityPublicId={} action={} user={} outcome={} correlationId={} message=\"{}\"",
                event.eventType(),
                event.domain(),
                event.entityType(),
                event.entityId(),
                event.entityPublicId(),
                event.action(),
                event.performedBy(),
                event.outcome(),
                correlationId,
                event.message());
    }

    private String resolveCorrelationId(final AuditEvent event) {
        if (event.correlationId() != null && !event.correlationId().isBlank()) {
            return event.correlationId();
        }
        final String fromHolder = CorrelationIdHolder.get();
        return fromHolder != null ? fromHolder : "N/A";
    }
}

