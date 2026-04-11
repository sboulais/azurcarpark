package com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper;

import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.FaultCode;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.IncidentType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFault;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceStatus;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.ObjectFactory;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.Severity;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.xml.datatype.DatatypeFactory;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.GregorianCalendar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * Tests de marshalling / unmarshalling JAXB des classes SOAP générées AAM.
 *
 * <p>Valide que les messages SOAP sont sérialisables et désérialisables
 * conformément aux critères de terminé de P2.042 :
 * <ul>
 *   <li>une requête interne produit un XML SOAP valide ;</li>
 *   <li>une réponse SOAP de référence est désérialisable vers le type attendu ;</li>
 *   <li>un fault SOAP de référence est interprétable.</li>
 * </ul>
 *
 * Instanciation directe, sans contexte Spring, sans base de données.
 */
class AamMaintenanceMarshallingTest {

    private static JAXBContext context;

    @BeforeAll
    static void setUpJaxb() throws JAXBException {
        // ObjectFactory inclut automatiquement le package-info.java (@XmlSchema namespace)
        context = JAXBContext.newInstance(ObjectFactory.class);
    }

    // --- Marshalling : modèle interne → XML ---

    @Test
    @DisplayName("doit sérialiser CreateMaintenanceRequestRequest en XML sans exception")
    void shouldMarshalCreateRequestToXml() throws Exception {
        final CreateMaintenanceRequestRequest request = buildCreateRequest();

        assertThatNoException().isThrownBy(() -> {
            final StringWriter writer = new StringWriter();
            final Marshaller m = context.createMarshaller();
            m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            m.marshal(request, writer);
            assertThat(writer.toString())
                    .contains("parkingSiteCode")
                    .contains("SITE-NI-01")
                    .contains("BARRIER_STUCK_OPEN")
                    .contains("HIGH");
        });
    }

    @Test
    @DisplayName("doit sérialiser MaintenanceFault en XML sans exception")
    void shouldMarshalFaultToXml() throws Exception {
        final MaintenanceFault fault = new MaintenanceFault();
        fault.setFaultCode(FaultCode.UNKNOWN_EQUIPMENT);
        fault.setFaultMessage("Équipement inconnu : BARRIER-A3");

        assertThatNoException().isThrownBy(() -> {
            final StringWriter writer = new StringWriter();
            final Marshaller m = context.createMarshaller();
            m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            m.marshal(fault, writer);
            assertThat(writer.toString())
                    .contains("UNKNOWN_EQUIPMENT")
                    .contains("Équipement inconnu");
        });
    }

    // --- Unmarshalling : XML → modèle SOAP ---

    @Test
    @DisplayName("doit désérialiser un XML CreateMaintenanceRequestResponse")
    void shouldUnmarshalCreateResponseFromXml() throws Exception {
        // elementFormDefault=UNQUALIFIED : seul l'élément racine porte le namespace,
        // les éléments enfants sont non qualifiés (pas de namespace propagé).
        final String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <ns:CreateMaintenanceRequestResponse
                    xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                    <partnerRequestId>AAM-2026-04001</partnerRequestId>
                    <status>PENDING</status>
                </ns:CreateMaintenanceRequestResponse>
                """;

        final Unmarshaller u = context.createUnmarshaller();
        final CreateMaintenanceRequestResponse response =
                (CreateMaintenanceRequestResponse) u.unmarshal(new StringReader(xml));

        assertThat(response.getPartnerRequestId()).isEqualTo("AAM-2026-04001");
        assertThat(response.getStatus()).isEqualTo(MaintenanceStatus.PENDING);
        assertThat(response.getEstimatedResponseAt()).isNull();
    }

    @Test
    @DisplayName("doit désérialiser un XML MaintenanceFault avec tous les champs")
    void shouldUnmarshalFaultFromXml() throws Exception {
        // elementFormDefault=UNQUALIFIED : seul l'élément racine porte le namespace.
        final String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <ns:MaintenanceFault
                    xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                    <faultCode>DUPLICATE_REQUEST</faultCode>
                    <faultMessage>Une demande est déjà en cours pour cet équipement.</faultMessage>
                </ns:MaintenanceFault>
                """;

        final Unmarshaller u = context.createUnmarshaller();
        final MaintenanceFault fault =
                (MaintenanceFault) u.unmarshal(new StringReader(xml));

        assertThat(fault.getFaultCode()).isEqualTo(FaultCode.DUPLICATE_REQUEST);
        assertThat(fault.getFaultMessage())
                .isEqualTo("Une demande est déjà en cours pour cet équipement.");
    }

    // --- Round-trip : marshal → unmarshal ---

    @Test
    @DisplayName("doit effectuer un round-trip marshal/unmarshal sans perte de données")
    void shouldRoundTripCreateRequest() throws Exception {
        final CreateMaintenanceRequestRequest original = buildCreateRequest();

        final StringWriter writer = new StringWriter();
        final Marshaller m = context.createMarshaller();
        m.marshal(original, writer);

        final Unmarshaller u = context.createUnmarshaller();
        final CreateMaintenanceRequestRequest restored =
                (CreateMaintenanceRequestRequest) u.unmarshal(new StringReader(writer.toString()));

        assertThat(restored.getParkingSiteCode()).isEqualTo(original.getParkingSiteCode());
        assertThat(restored.getBarrierCode()).isEqualTo(original.getBarrierCode());
        assertThat(restored.getIncidentType()).isEqualTo(original.getIncidentType());
        assertThat(restored.getSeverity()).isEqualTo(original.getSeverity());
        assertThat(restored.getDescription()).isEqualTo(original.getDescription());
    }

    // -------------------------------------------------------------------------

    private CreateMaintenanceRequestRequest buildCreateRequest() throws Exception {
        final CreateMaintenanceRequestRequest request = new CreateMaintenanceRequestRequest();
        request.setParkingSiteCode("SITE-NI-01");
        request.setBarrierCode("BARRIER-A3");
        request.setIncidentType(IncidentType.BARRIER_STUCK_OPEN);
        request.setSeverity(Severity.HIGH);
        request.setDescription("Barrière bloquée en position ouverte.");
        request.setReportedAt(
                DatatypeFactory.newInstance().newXMLGregorianCalendar(new GregorianCalendar()));
        return request;
    }
}

