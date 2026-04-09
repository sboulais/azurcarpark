package com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper;

import com.azurcarpark.demo.integration.application.model.MaintenanceRequestStatus;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestStatusResult;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.FaultCode;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFault;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceStatus;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.time.Instant;
import java.util.GregorianCalendar;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link AamMaintenanceSoapResponseMapper}.
 *
 * Instanciation directe, sans contexte Spring.
 */
class AamMaintenanceSoapResponseMapperTest {

    private AamMaintenanceSoapResponseMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new AamMaintenanceSoapResponseMapper();
    }

    // --- toCreateResult ---

    @Test
    @DisplayName("doit mapper une réponse de création avec statut PENDING")
    void shouldMapCreateResponseWithPendingStatus() throws Exception {
        final CreateMaintenanceRequestResponse response =
                buildCreateResponse("AAM-2026-04001", MaintenanceStatus.PENDING, xmlNow());

        final MaintenanceRequestResult result = mapper.toCreateResult(response);

        assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04001");
        assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.PENDING);
        assertThat(result.estimatedResponseAt()).isNotNull();
    }

    @Test
    @DisplayName("doit mapper une réponse de création avec estimatedResponseAt null")
    void shouldMapCreateResponseWithNullEstimatedDate() throws Exception {
        final CreateMaintenanceRequestResponse response =
                buildCreateResponse("AAM-2026-04002", MaintenanceStatus.REJECTED, null);

        final MaintenanceRequestResult result = mapper.toCreateResult(response);

        assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04002");
        assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.REJECTED);
        assertThat(result.estimatedResponseAt()).isNull();
    }

    // --- toStatusResult ---

    @Test
    @DisplayName("doit mapper une réponse de statut IN_PROGRESS avec technicien")
    void shouldMapStatusResponseInProgressWithTechnician() throws Exception {
        final GetMaintenanceRequestStatusResponse response =
                new GetMaintenanceRequestStatusResponse();
        response.setPartnerRequestId("AAM-2026-04001");
        response.setStatus(MaintenanceStatus.IN_PROGRESS);
        response.setUpdatedAt(xmlNow());
        response.setTechnicianName("Jean Dupont");
        response.setResolutionNotes(null);

        final MaintenanceRequestStatusResult result = mapper.toStatusResult(response);

        assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04001");
        assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.IN_PROGRESS);
        assertThat(result.updatedAt()).isNotNull();
        assertThat(result.technicianName()).isEqualTo("Jean Dupont");
        assertThat(result.resolutionNotes()).isNull();
    }

    @Test
    @DisplayName("doit mapper une réponse de statut COMPLETED avec notes de résolution")
    void shouldMapStatusResponseCompletedWithNotes() throws Exception {
        final GetMaintenanceRequestStatusResponse response =
                new GetMaintenanceRequestStatusResponse();
        response.setPartnerRequestId("AAM-2026-04001");
        response.setStatus(MaintenanceStatus.COMPLETED);
        response.setUpdatedAt(xmlNow());
        response.setTechnicianName("Marie Martin");
        response.setResolutionNotes("Ressort de rappel remplacé. Barrière opérationnelle.");

        final MaintenanceRequestStatusResult result = mapper.toStatusResult(response);

        assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.COMPLETED);
        assertThat(result.resolutionNotes())
                .isEqualTo("Ressort de rappel remplacé. Barrière opérationnelle.");
    }

    @Test
    @DisplayName("doit mapper une réponse de statut sans champs optionnels")
    void shouldMapStatusResponseWithNoOptionalFields() throws Exception {
        final GetMaintenanceRequestStatusResponse response =
                new GetMaintenanceRequestStatusResponse();
        response.setPartnerRequestId("AAM-2026-04003");
        response.setStatus(MaintenanceStatus.PENDING);
        response.setUpdatedAt(xmlNow());

        final MaintenanceRequestStatusResult result = mapper.toStatusResult(response);

        assertThat(result.technicianName()).isNull();
        assertThat(result.resolutionNotes()).isNull();
    }

    @Test
    @DisplayName("doit mapper tous les statuts SOAP vers les statuts internes correspondants")
    void shouldMapAllSoapStatusesToInternalStatuses() throws Exception {
        for (final MaintenanceStatus soapStatus : MaintenanceStatus.values()) {
            final GetMaintenanceRequestStatusResponse response =
                    new GetMaintenanceRequestStatusResponse();
            response.setPartnerRequestId("AAM-T");
            response.setStatus(soapStatus);
            response.setUpdatedAt(xmlNow());

            final MaintenanceRequestStatusResult result = mapper.toStatusResult(response);

            assertThat(result.status().name()).isEqualTo(soapStatus.name());
        }
    }

    // --- toFault ---

    @Test
    @DisplayName("doit mapper une fault UNKNOWN_EQUIPMENT vers le modèle interne")
    void shouldMapUnknownEquipmentFaultToInternalModel() {
        final MaintenanceFault soapFault = new MaintenanceFault();
        soapFault.setFaultCode(FaultCode.UNKNOWN_EQUIPMENT);
        soapFault.setFaultMessage("L'équipement BARRIER-A3 est inconnu du système AAM.");

        final PartnerMaintenanceFault fault = mapper.toFault(soapFault);

        assertThat(fault.faultCode()).isEqualTo("UNKNOWN_EQUIPMENT");
        assertThat(fault.faultMessage())
                .isEqualTo("L'équipement BARRIER-A3 est inconnu du système AAM.");
    }

    @Test
    @DisplayName("doit mapper une fault DUPLICATE_REQUEST vers le modèle interne")
    void shouldMapDuplicateRequestFaultToInternalModel() {
        final MaintenanceFault soapFault = new MaintenanceFault();
        soapFault.setFaultCode(FaultCode.DUPLICATE_REQUEST);
        soapFault.setFaultMessage("Une demande est déjà en cours pour cet équipement.");

        final PartnerMaintenanceFault fault = mapper.toFault(soapFault);

        assertThat(fault.faultCode()).isEqualTo("DUPLICATE_REQUEST");
        assertThat(fault).isInstanceOf(Exception.class);
        assertThat(fault.getMessage())
                .isEqualTo("Une demande est déjà en cours pour cet équipement.");
    }

    // --- Conversions temporelles ---

    @Test
    @DisplayName("doit conserver le même instant lors de la conversion XMLGregorianCalendar → Instant")
    void shouldPreserveInstantWhenConvertingXmlDateTime() throws Exception {
        final Instant expected = Instant.parse("2026-04-09T14:00:00Z");
        final GregorianCalendar cal = new GregorianCalendar();
        cal.setTimeInMillis(expected.toEpochMilli());
        final XMLGregorianCalendar xmlCal =
                DatatypeFactory.newInstance().newXMLGregorianCalendar(cal);

        final GetMaintenanceRequestStatusResponse response =
                new GetMaintenanceRequestStatusResponse();
        response.setPartnerRequestId("AAM-T");
        response.setStatus(MaintenanceStatus.ACCEPTED);
        response.setUpdatedAt(xmlCal);

        final MaintenanceRequestStatusResult result = mapper.toStatusResult(response);

        assertThat(result.updatedAt()).isEqualTo(expected);
    }

    // -------------------------------------------------------------------------

    private CreateMaintenanceRequestResponse buildCreateResponse(
            final String requestId,
            final MaintenanceStatus status,
            final XMLGregorianCalendar estimatedResponseAt) {

        final CreateMaintenanceRequestResponse response =
                new CreateMaintenanceRequestResponse();
        response.setPartnerRequestId(requestId);
        response.setStatus(status);
        response.setEstimatedResponseAt(estimatedResponseAt);
        return response;
    }

    private XMLGregorianCalendar xmlNow() throws Exception {
        return DatatypeFactory.newInstance()
                .newXMLGregorianCalendar(new GregorianCalendar());
    }
}

