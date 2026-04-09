package com.azurcarpark.demo.integration.infrastructure.soap.aam.client;

import com.azurcarpark.demo.common.audit.support.CorrelationIdHolder;
import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import com.azurcarpark.demo.integration.api.PartnerMaintenancePort;
import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestStatusResult;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.config.AamSoapProperties;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.AamMaintenancePortType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFaultMessage;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper.AamMaintenanceSoapRequestMapper;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper.AamMaintenanceSoapResponseMapper;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import com.azurcarpark.demo.integration.log.SoapExchange;
import com.azurcarpark.demo.integration.log.SoapExchangeLogger;
import jakarta.xml.ws.WebServiceException;
import org.springframework.stereotype.Component;

/**
 * Adaptateur runtime AAM implémentant {@link PartnerMaintenancePort}.
 *
 * <p>Responsabilités :
 * <ol>
 *   <li>Déléguer le mapping requête/réponse aux mappers P2.042.</li>
 *   <li>Appeler le proxy CXF {@link AamMaintenancePortType}.</li>
 *   <li>Retenter l'appel sur les erreurs transitoires (voir {@link #isRetryable}).</li>
 *   <li>Convertir les faults SOAP en {@link PartnerMaintenanceFault} (erreur fonctionnelle).</li>
 *   <li>Convertir les erreurs réseau en {@link TechnicalException} (erreur technique).</li>
 *   <li>Journaliser chaque tentative via {@link SoapExchangeLogger}.</li>
 * </ol>
 *
 * <p>Ce composant ne logue jamais les credentials. Les classes CXF générées
 * ne sont jamais exposées au-delà de ce package.
 *
 * <p>Pour ajouter un futur partenaire, créer une implémentation analogue dans
 * {@code infrastructure.soap.<partenaire>/} sans modifier ce fichier.
 */
@Component
public class AamMaintenanceAdapter implements PartnerMaintenancePort {

    /** Identifiant du partenaire tel qu'il apparaît dans les logs SOAP. */
    private static final String PARTNER_ID = "AAM";

    /** Faults SOAP pour lesquelles un retry est pertinent (erreurs transitoires). */
    private static final java.util.Set<String> RETRYABLE_FAULT_CODES = java.util.Set.of(
            "SERVICE_UNAVAILABLE",
            "TECHNICAL_ERROR"
    );

    private final AamMaintenancePortType port;
    private final AamMaintenanceSoapRequestMapper requestMapper;
    private final AamMaintenanceSoapResponseMapper responseMapper;
    private final SoapExchangeLogger soapExchangeLogger;
    private final AamSoapProperties props;

    public AamMaintenanceAdapter(
            final AamMaintenancePortType port,
            final AamMaintenanceSoapRequestMapper requestMapper,
            final AamMaintenanceSoapResponseMapper responseMapper,
            final SoapExchangeLogger soapExchangeLogger,
            final AamSoapProperties props) {
        this.port = port;
        this.requestMapper = requestMapper;
        this.responseMapper = responseMapper;
        this.soapExchangeLogger = soapExchangeLogger;
        this.props = props;
    }

    // =========================================================================
    // PartnerMaintenancePort — implémentation
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>Stratégie :
     * <ul>
     *   <li>Faults fonctionnelles non retryables ({@code INVALID_REQUEST},
     *       {@code UNKNOWN_EQUIPMENT}, {@code DUPLICATE_REQUEST}) → propagation immédiate.</li>
     *   <li>Faults transitoires ({@code SERVICE_UNAVAILABLE}, {@code TECHNICAL_ERROR})
     *       → retry jusqu'à {@code maxRetries} fois, puis propagation.</li>
     *   <li>Erreurs réseau/CXF ({@link WebServiceException}) → retry, puis
     *       {@link TechnicalException} avec code {@code PARTNER_SOAP_ERROR}.</li>
     * </ul>
     */
    @Override
    public MaintenanceRequestResult createMaintenanceRequest(
            final MaintenanceRequestCommand command) throws PartnerMaintenanceFault {

        Throwable lastError = null;

        for (int attempt = 0; attempt <= props.getMaxRetries(); attempt++) {
            if (attempt > 0) {
                sleepBeforeRetry();
            }

            final long start = System.currentTimeMillis();
            try {
                final var soapRequest = requestMapper.toSoapCreateRequest(command);
                final var soapResponse = port.createMaintenanceRequest(soapRequest);
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "createMaintenanceRequest", "200", durationMs,
                        SoapExchange.SoapResult.SUCCESS, null));

                return responseMapper.toCreateResult(soapResponse);

            } catch (MaintenanceFaultMessage e) {
                final PartnerMaintenanceFault fault = responseMapper.toFault(e.getFaultInfo());
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "createMaintenanceRequest", "FAULT", durationMs,
                        SoapExchange.SoapResult.FAILURE,
                        fault.faultCode() + ": " + fault.faultMessage()));

                if (!isRetryable(fault.faultCode())) {
                    throw fault;
                }
                lastError = fault;

            } catch (WebServiceException e) {
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "createMaintenanceRequest", "ERROR", durationMs,
                        SoapExchange.SoapResult.FAILURE, e.getMessage()));

                lastError = e;
            }
        }

        return throwExhausted("createMaintenanceRequest", lastError);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Même stratégie de retry et gestion d'erreurs que
     * {@link #createMaintenanceRequest(MaintenanceRequestCommand)}.
     */
    @Override
    public MaintenanceRequestStatusResult getMaintenanceRequestStatus(
            final String partnerRequestId) throws PartnerMaintenanceFault {

        Throwable lastError = null;

        for (int attempt = 0; attempt <= props.getMaxRetries(); attempt++) {
            if (attempt > 0) {
                sleepBeforeRetry();
            }

            final long start = System.currentTimeMillis();
            try {
                final var soapRequest = requestMapper.toSoapStatusRequest(partnerRequestId);
                final var soapResponse = port.getMaintenanceRequestStatus(soapRequest);
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "getMaintenanceRequestStatus", "200", durationMs,
                        SoapExchange.SoapResult.SUCCESS, null));

                return responseMapper.toStatusResult(soapResponse);

            } catch (MaintenanceFaultMessage e) {
                final PartnerMaintenanceFault fault = responseMapper.toFault(e.getFaultInfo());
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "getMaintenanceRequestStatus", "FAULT", durationMs,
                        SoapExchange.SoapResult.FAILURE,
                        fault.faultCode() + ": " + fault.faultMessage()));

                if (!isRetryable(fault.faultCode())) {
                    throw fault;
                }
                lastError = fault;

            } catch (WebServiceException e) {
                final long durationMs = System.currentTimeMillis() - start;

                soapExchangeLogger.record(buildExchange(
                        "getMaintenanceRequestStatus", "ERROR", durationMs,
                        SoapExchange.SoapResult.FAILURE, e.getMessage()));

                lastError = e;
            }
        }

        return throwExhausted("getMaintenanceRequestStatus", lastError);
    }

    // =========================================================================
    // Helpers privés
    // =========================================================================

    /**
     * Construit un {@link SoapExchange} pour la journalisation d'un appel AAM sortant.
     * Le {@code correlationId} est résolu depuis {@link CorrelationIdHolder}.
     */
    private SoapExchange buildExchange(
            final String operation,
            final String statusCode,
            final long durationMs,
            final SoapExchange.SoapResult result,
            final String errorMessage) {

        return new SoapExchange(
                PARTNER_ID, operation, SoapExchange.SoapDirection.OUT,
                statusCode, durationMs, CorrelationIdHolder.get(),
                result, errorMessage);
    }

    /**
     * Détermine si une fault SOAP est retryable (erreur transitoire côté partenaire).
     *
     * <p>Codes non retryables (rejet fonctionnel définitif) :
     * {@code INVALID_REQUEST}, {@code UNKNOWN_EQUIPMENT}, {@code DUPLICATE_REQUEST}.
     *
     * <p>Codes retryables (indisponibilité temporaire) :
     * {@code SERVICE_UNAVAILABLE}, {@code TECHNICAL_ERROR}.
     *
     * @param faultCode le code de fault issu de {@link PartnerMaintenanceFault#faultCode()}
     * @return {@code true} si l'appel peut être rejoué
     */
    private boolean isRetryable(final String faultCode) {
        return RETRYABLE_FAULT_CODES.contains(faultCode);
    }

    /**
     * Pause entre deux tentatives.
     *
     * @throws TechnicalException si le thread est interrompu pendant l'attente
     */
    private void sleepBeforeRetry() {
        try {
            Thread.sleep(props.getRetryDelayMs());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new TechnicalException(
                    ErrorCode.PARTNER_SOAP_ERROR,
                    "Retry SOAP AAM interrompu.", ie);
        }
    }

    /**
     * Appelé quand toutes les tentatives ont été épuisées.
     *
     * <p>Si le dernier échec était une fault retryable → propage la
     * {@link PartnerMaintenanceFault}. Sinon (erreur réseau) → lève une
     * {@link TechnicalException}.
     *
     * @param operation  nom de l'opération SOAP (pour le message d'erreur)
     * @param lastError  dernière exception capturée
     * @param <T>        type de retour attendu (permet l'usage dans les deux méthodes)
     * @throws PartnerMaintenanceFault si le dernier échec était une fault fonctionnelle transitoire
     */
    private <T> T throwExhausted(final String operation, final Throwable lastError)
            throws PartnerMaintenanceFault {

        if (lastError instanceof PartnerMaintenanceFault fault) {
            throw fault;
        }
        throw new TechnicalException(
                ErrorCode.PARTNER_SOAP_ERROR,
                "Appel SOAP AAM [" + operation + "] échoué après "
                        + (props.getMaxRetries() + 1) + " tentative(s).",
                lastError);
    }
}

