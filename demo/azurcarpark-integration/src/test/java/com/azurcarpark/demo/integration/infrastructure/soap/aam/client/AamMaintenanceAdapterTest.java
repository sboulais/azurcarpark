package com.azurcarpark.demo.integration.infrastructure.soap.aam.client;

import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceRequestStatus;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestStatusResult;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.config.AamSoapProperties;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.AamMaintenancePortType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.FaultCode;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFault;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFaultMessage;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper.AamMaintenanceSoapRequestMapper;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper.AamMaintenanceSoapResponseMapper;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import com.azurcarpark.demo.integration.log.SoapExchange;
import com.azurcarpark.demo.integration.log.SoapExchangeLogger;
import jakarta.xml.ws.WebServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de {@link AamMaintenanceAdapter}.
 *
 * <p>Instanciation directe avec mocks Mockito — aucun contexte Spring, aucune base de données.
 * Le délai de retry est fixé à 0 ms pour éviter de ralentir la suite de tests.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AamMaintenanceAdapter — tests unitaires")
class AamMaintenanceAdapterTest {

    @Mock
    private AamMaintenancePortType port;
    @Mock
    private AamMaintenanceSoapRequestMapper requestMapper;
    @Mock
    private AamMaintenanceSoapResponseMapper responseMapper;
    @Mock
    private SoapExchangeLogger soapExchangeLogger;

    private AamSoapProperties props;
    private AamMaintenanceAdapter adapter;

    /** Commande de test réutilisable. */
    private MaintenanceRequestCommand sampleCommand;

    @BeforeEach
    void setUp() {
        props = new AamSoapProperties();
        props.setMaxRetries(2);
        props.setRetryDelayMs(0L); // pas de délai dans les tests

        adapter = new AamMaintenanceAdapter(port, requestMapper, responseMapper,
                soapExchangeLogger, props);

        sampleCommand = new MaintenanceRequestCommand(
                "SITE-NI-01", "BARRIER-A3",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                "Test incident",
                Instant.parse("2026-04-09T08:00:00Z"));
    }

    // =========================================================================
    // createMaintenanceRequest — flux nominaux
    // =========================================================================

    @Test
    @DisplayName("createMaintenanceRequest — doit retourner le résultat mappé en cas de succès")
    void createMaintenanceRequest_shouldReturnMappedResult_onSuccess() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        final CreateMaintenanceRequestResponse soapResp = new CreateMaintenanceRequestResponse();
        final MaintenanceRequestResult expectedResult = new MaintenanceRequestResult(
                "AAM-2026-04001", MaintenanceRequestStatus.PENDING, null);

        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);
        when(port.createMaintenanceRequest(soapReq)).thenReturn(soapResp);
        when(responseMapper.toCreateResult(soapResp)).thenReturn(expectedResult);

        final MaintenanceRequestResult result = adapter.createMaintenanceRequest(sampleCommand);

        assertThat(result).isEqualTo(expectedResult);
        verify(port, times(1)).createMaintenanceRequest(soapReq);
    }

    @Test
    @DisplayName("createMaintenanceRequest — doit journaliser SUCCESS sur un appel nominal")
    void createMaintenanceRequest_shouldLogSuccess_onNominalCall() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        final CreateMaintenanceRequestResponse soapResp = new CreateMaintenanceRequestResponse();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);
        when(port.createMaintenanceRequest(soapReq)).thenReturn(soapResp);
        when(responseMapper.toCreateResult(soapResp))
                .thenReturn(new MaintenanceRequestResult("AAM-001", MaintenanceRequestStatus.PENDING, null));

        adapter.createMaintenanceRequest(sampleCommand);

        final ArgumentCaptor<SoapExchange> captor = ArgumentCaptor.forClass(SoapExchange.class);
        verify(soapExchangeLogger, times(1)).record(captor.capture());

        final SoapExchange logged = captor.getValue();
        assertThat(logged.partner()).isEqualTo("AAM");
        assertThat(logged.operationType()).isEqualTo("createMaintenanceRequest");
        assertThat(logged.result()).isEqualTo(SoapExchange.SoapResult.SUCCESS);
        assertThat(logged.direction()).isEqualTo(SoapExchange.SoapDirection.OUT);
    }

    // =========================================================================
    // createMaintenanceRequest — faults non retryables
    // =========================================================================

    @Test
    @DisplayName("createMaintenanceRequest — UNKNOWN_EQUIPMENT : propagation immédiate sans retry")
    void createMaintenanceRequest_shouldPropagateImmediately_onNonRetryableFault() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.UNKNOWN_EQUIPMENT, "Barrière inconnue");
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Barrière inconnue", soapFault));
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("UNKNOWN_EQUIPMENT", "Barrière inconnue"));

        assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand))
                .isInstanceOf(PartnerMaintenanceFault.class)
                .extracting(e -> ((PartnerMaintenanceFault) e).faultCode())
                .isEqualTo("UNKNOWN_EQUIPMENT");

        // Une seule tentative — pas de retry sur fault fonctionnelle
        verify(port, times(1)).createMaintenanceRequest(any());
    }

    @Test
    @DisplayName("createMaintenanceRequest — INVALID_REQUEST : propagation immédiate sans retry")
    void createMaintenanceRequest_shouldPropagateImmediately_onInvalidRequest() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.INVALID_REQUEST, "Requête invalide");
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Requête invalide", soapFault));
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("INVALID_REQUEST", "Requête invalide"));

        assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand))
                .isInstanceOf(PartnerMaintenanceFault.class);

        verify(port, times(1)).createMaintenanceRequest(any());
    }

    @Test
    @DisplayName("createMaintenanceRequest — DUPLICATE_REQUEST : propagation immédiate sans retry")
    void createMaintenanceRequest_shouldPropagateImmediately_onDuplicateRequest() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.DUPLICATE_REQUEST, "Doublon");
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Doublon", soapFault));
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("DUPLICATE_REQUEST", "Doublon"));

        assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand))
                .isInstanceOf(PartnerMaintenanceFault.class)
                .extracting(e -> ((PartnerMaintenanceFault) e).faultCode())
                .isEqualTo("DUPLICATE_REQUEST");

        verify(port, times(1)).createMaintenanceRequest(any());
    }

    // =========================================================================
    // createMaintenanceRequest — faults retryables (SERVICE_UNAVAILABLE)
    // =========================================================================

    @Test
    @DisplayName("createMaintenanceRequest — SERVICE_UNAVAILABLE : 3 tentatives puis PartnerMaintenanceFault")
    void createMaintenanceRequest_shouldRetryAndPropagateFault_onServiceUnavailable() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.SERVICE_UNAVAILABLE, "Service indisponible");
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Service indisponible", soapFault));
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("SERVICE_UNAVAILABLE", "Service indisponible"));

        assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand))
                .isInstanceOf(PartnerMaintenanceFault.class)
                .extracting(e -> ((PartnerMaintenanceFault) e).faultCode())
                .isEqualTo("SERVICE_UNAVAILABLE");

        // 1 tentative initiale + 2 retries = 3 appels (maxRetries=2)
        verify(port, times(3)).createMaintenanceRequest(any());
        // 3 logs FAILURE
        verify(soapExchangeLogger, times(3)).record(any());
    }

    @Test
    @DisplayName("createMaintenanceRequest — réussite au 2e essai après SERVICE_UNAVAILABLE")
    void createMaintenanceRequest_shouldSucceedOnRetry_afterServiceUnavailable() throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        final CreateMaintenanceRequestResponse soapResp = new CreateMaintenanceRequestResponse();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.SERVICE_UNAVAILABLE, "Indisponible");
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Indisponible", soapFault))
                .thenReturn(soapResp);
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("SERVICE_UNAVAILABLE", "Indisponible"));
        final MaintenanceRequestResult expected =
                new MaintenanceRequestResult("AAM-002", MaintenanceRequestStatus.PENDING, null);
        when(responseMapper.toCreateResult(soapResp)).thenReturn(expected);

        final MaintenanceRequestResult result = adapter.createMaintenanceRequest(sampleCommand);

        assertThat(result).isEqualTo(expected);
        verify(port, times(2)).createMaintenanceRequest(any());
    }

    // =========================================================================
    // createMaintenanceRequest — erreur réseau (WebServiceException)
    // =========================================================================

    @Test
    @DisplayName("createMaintenanceRequest — WebServiceException épuisée → TechnicalException")
    void createMaintenanceRequest_shouldThrowTechnicalException_onExhaustedWebServiceException()
            throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new WebServiceException("Connection refused"));

        assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand))
                .isInstanceOf(TechnicalException.class)
                .extracting(e -> ((TechnicalException) e).getErrorCode())
                .isEqualTo(ErrorCode.PARTNER_SOAP_ERROR);

        // 3 tentatives (maxRetries=2)
        verify(port, times(3)).createMaintenanceRequest(any());
    }

    @Test
    @DisplayName("createMaintenanceRequest — WebServiceException puis succès → résultat retourné")
    void createMaintenanceRequest_shouldReturnResult_afterTransientWebServiceException()
            throws Exception {
        final CreateMaintenanceRequestRequest soapReq = new CreateMaintenanceRequestRequest();
        final CreateMaintenanceRequestResponse soapResp = new CreateMaintenanceRequestResponse();
        when(requestMapper.toSoapCreateRequest(sampleCommand)).thenReturn(soapReq);
        when(port.createMaintenanceRequest(soapReq))
                .thenThrow(new WebServiceException("Timeout"))
                .thenReturn(soapResp);
        final MaintenanceRequestResult expected =
                new MaintenanceRequestResult("AAM-003", MaintenanceRequestStatus.PENDING, null);
        when(responseMapper.toCreateResult(soapResp)).thenReturn(expected);

        final MaintenanceRequestResult result = adapter.createMaintenanceRequest(sampleCommand);

        assertThat(result).isEqualTo(expected);
        verify(port, times(2)).createMaintenanceRequest(any());
    }

    // =========================================================================
    // getMaintenanceRequestStatus — flux nominaux
    // =========================================================================

    @Test
    @DisplayName("getMaintenanceRequestStatus — doit retourner le statut mappé en cas de succès")
    void getMaintenanceRequestStatus_shouldReturnMappedResult_onSuccess() throws Exception {
        final GetMaintenanceRequestStatusRequest soapReq = new GetMaintenanceRequestStatusRequest();
        final GetMaintenanceRequestStatusResponse soapResp = new GetMaintenanceRequestStatusResponse();
        final MaintenanceRequestStatusResult expected = new MaintenanceRequestStatusResult(
                "AAM-2026-04001", MaintenanceRequestStatus.IN_PROGRESS,
                Instant.parse("2026-04-09T10:00:00Z"), "Jean Dupont", null);

        when(requestMapper.toSoapStatusRequest("AAM-2026-04001")).thenReturn(soapReq);
        when(port.getMaintenanceRequestStatus(soapReq)).thenReturn(soapResp);
        when(responseMapper.toStatusResult(soapResp)).thenReturn(expected);

        final MaintenanceRequestStatusResult result =
                adapter.getMaintenanceRequestStatus("AAM-2026-04001");

        assertThat(result).isEqualTo(expected);
        verify(port, times(1)).getMaintenanceRequestStatus(soapReq);
    }

    @Test
    @DisplayName("getMaintenanceRequestStatus — doit journaliser SUCCESS sur un appel nominal")
    void getMaintenanceRequestStatus_shouldLogSuccess_onNominalCall() throws Exception {
        final GetMaintenanceRequestStatusRequest soapReq = new GetMaintenanceRequestStatusRequest();
        final GetMaintenanceRequestStatusResponse soapResp = new GetMaintenanceRequestStatusResponse();
        when(requestMapper.toSoapStatusRequest("AAM-001")).thenReturn(soapReq);
        when(port.getMaintenanceRequestStatus(soapReq)).thenReturn(soapResp);
        when(responseMapper.toStatusResult(soapResp)).thenReturn(
                new MaintenanceRequestStatusResult("AAM-001", MaintenanceRequestStatus.PENDING,
                        Instant.now(), null, null));

        adapter.getMaintenanceRequestStatus("AAM-001");

        final ArgumentCaptor<SoapExchange> captor = ArgumentCaptor.forClass(SoapExchange.class);
        verify(soapExchangeLogger, times(1)).record(captor.capture());

        final SoapExchange logged = captor.getValue();
        assertThat(logged.partner()).isEqualTo("AAM");
        assertThat(logged.operationType()).isEqualTo("getMaintenanceRequestStatus");
        assertThat(logged.result()).isEqualTo(SoapExchange.SoapResult.SUCCESS);
    }

    @Test
    @DisplayName("getMaintenanceRequestStatus — WebServiceException épuisée → TechnicalException")
    void getMaintenanceRequestStatus_shouldThrowTechnicalException_onExhaustedWebServiceException()
            throws Exception {
        final GetMaintenanceRequestStatusRequest soapReq = new GetMaintenanceRequestStatusRequest();
        when(requestMapper.toSoapStatusRequest("AAM-999")).thenReturn(soapReq);
        when(port.getMaintenanceRequestStatus(soapReq))
                .thenThrow(new WebServiceException("Timeout"));

        assertThatThrownBy(() -> adapter.getMaintenanceRequestStatus("AAM-999"))
                .isInstanceOf(TechnicalException.class)
                .extracting(e -> ((TechnicalException) e).getErrorCode())
                .isEqualTo(ErrorCode.PARTNER_SOAP_ERROR);

        verify(port, times(3)).getMaintenanceRequestStatus(any());
    }

    @Test
    @DisplayName("getMaintenanceRequestStatus — FAULT non retryable : propagation immédiate")
    void getMaintenanceRequestStatus_shouldPropagateImmediately_onNonRetryableFault()
            throws Exception {
        final GetMaintenanceRequestStatusRequest soapReq = new GetMaintenanceRequestStatusRequest();
        when(requestMapper.toSoapStatusRequest("AAM-404")).thenReturn(soapReq);

        final MaintenanceFault soapFault = buildSoapFault(FaultCode.UNKNOWN_EQUIPMENT, "Inconnu");
        when(port.getMaintenanceRequestStatus(soapReq))
                .thenThrow(new MaintenanceFaultMessage("Inconnu", soapFault));
        when(responseMapper.toFault(soapFault))
                .thenReturn(new PartnerMaintenanceFault("UNKNOWN_EQUIPMENT", "Inconnu"));

        assertThatThrownBy(() -> adapter.getMaintenanceRequestStatus("AAM-404"))
                .isInstanceOf(PartnerMaintenanceFault.class);

        verify(port, times(1)).getMaintenanceRequestStatus(any());
    }

    // =========================================================================
    // Helpers de test
    // =========================================================================

    private static MaintenanceFault buildSoapFault(final FaultCode code, final String message) {
        final MaintenanceFault fault = new MaintenanceFault();
        fault.setFaultCode(code);
        fault.setFaultMessage(message);
        return fault;
    }
}

