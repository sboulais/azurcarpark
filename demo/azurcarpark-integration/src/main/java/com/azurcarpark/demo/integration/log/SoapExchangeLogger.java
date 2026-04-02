package com.azurcarpark.demo.integration.log;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Service centralisé de journalisation des échanges SOAP pour AzurCarPark.
 *
 * <p>Journalise chaque appel SOAP sortant (ou entrant) avec les partenaires
 * externes selon la convention de logs P1.007.
 *
 * <p>Format de log pour un échange réussi ({@link SoapExchange.SoapResult#SUCCESS}) :
 * <pre>
 * event=SOAP_CALL partner={partner} type={type} direction={direction}
 *   status={status} durationMs={duration} correlationId={id} result=SUCCESS
 * </pre>
 *
 * <p>Format de log pour un échange en échec ({@link SoapExchange.SoapResult#FAILURE}) :
 * <pre>
 * event=SOAP_CALL partner={partner} type={type} direction={direction}
 *   status={status} durationMs={duration} correlationId={id} result=FAILURE error="{message}"
 * </pre>
 *
 * <p>Le {@code correlationId} est résolu dans l'ordre suivant :
 * <ol>
 *   <li>valeur portée par l'échange lui-même ;</li>
 *   <li>valeur présente dans {@link CorrelationIdHolder} (thread courant) ;</li>
 *   <li>valeur de repli {@code "n/a"}.</li>
 * </ol>
 *
 * <p>Ce service est destiné à être appelé dans chaque client SOAP du module
 * {@code azurcarpark-integration} immédiatement après l'appel partenaire.
 */
@Service
public class SoapExchangeLogger {

    private static final Logger log = LoggerFactory.getLogger(SoapExchangeLogger.class);

    /**
     * Journalise un échange SOAP.
     *
     * <p>Les échanges en échec sont loggés au niveau {@code WARN} ;
     * les échanges réussis au niveau {@code INFO}.
     *
     * @param exchange l'échange à journaliser (ne doit pas être {@code null})
     */
    public void record(final SoapExchange exchange) {
        final String correlationId = resolveCorrelationId(exchange);
        if (exchange.result() == SoapExchange.SoapResult.FAILURE) {
            log.warn(
                    "event=SOAP_CALL partner={} type={} direction={} status={} durationMs={} correlationId={} result={} error=\"{}\"",
                    exchange.partner(),
                    exchange.operationType(),
                    exchange.direction(),
                    exchange.statusCode(),
                    exchange.durationMs(),
                    correlationId,
                    exchange.result(),
                    exchange.errorMessage() != null ? exchange.errorMessage() : "");
        } else {
            log.info(
                    "event=SOAP_CALL partner={} type={} direction={} status={} durationMs={} correlationId={} result={}",
                    exchange.partner(),
                    exchange.operationType(),
                    exchange.direction(),
                    exchange.statusCode(),
                    exchange.durationMs(),
                    correlationId,
                    exchange.result());
        }
    }

    private static String resolveCorrelationId(final SoapExchange exchange) {
        if (exchange.correlationId() != null && !exchange.correlationId().isBlank()) {
            return exchange.correlationId();
        }
        final String fromHolder = CorrelationIdHolder.get();
        return fromHolder != null ? fromHolder : "n/a";
    }
}

