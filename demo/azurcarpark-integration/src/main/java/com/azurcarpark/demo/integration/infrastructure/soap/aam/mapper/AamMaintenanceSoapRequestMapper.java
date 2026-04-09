package com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper;

import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.IncidentType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.Severity;
import org.springframework.stereotype.Component;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * Mapper AAM — transformation du modèle interne vers les objets SOAP générés (requêtes).
 *
 * <p>Règles de mapping :
 * <ul>
 *   <li>{@link com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType}
 *       → {@link IncidentType} via {@code fromValue(enum.name())} ; les noms d'enum sont
 *       identiques entre le modèle interne et le WSDL AAM.</li>
 *   <li>{@link com.azurcarpark.demo.integration.application.model.MaintenanceSeverity}
 *       → {@link Severity} via {@code fromValue(enum.name())}.</li>
 *   <li>{@link MaintenanceRequestCommand#reportedAt()} ({@link Instant}) →
 *       {@link XMLGregorianCalendar} en UTC.</li>
 *   <li>{@link MaintenanceRequestCommand#description()} peut être {@code null} ;
 *       le champ est optionnel ({@code minOccurs="0"}) dans le WSDL.</li>
 * </ul>
 */
@Component
public class AamMaintenanceSoapRequestMapper {

    /**
     * Transforme une commande interne en requête SOAP {@code createMaintenanceRequest}.
     *
     * @param command la commande interne
     * @return l'objet SOAP prêt à être envoyé au port AAM
     */
    public CreateMaintenanceRequestRequest toSoapCreateRequest(
            final MaintenanceRequestCommand command) {

        final CreateMaintenanceRequestRequest request = new CreateMaintenanceRequestRequest();
        request.setParkingSiteCode(command.parkingSiteCode());
        request.setBarrierCode(command.barrierCode());
        request.setIncidentType(IncidentType.fromValue(command.incidentType().name()));
        request.setSeverity(Severity.fromValue(command.severity().name()));
        request.setDescription(command.description());
        request.setReportedAt(toXmlDateTime(command.reportedAt()));
        return request;
    }

    /**
     * Transforme un identifiant partenaire en requête SOAP {@code getMaintenanceRequestStatus}.
     *
     * @param partnerRequestId l'identifiant attribué par AAM à la création
     * @return l'objet SOAP prêt à être envoyé au port AAM
     */
    public GetMaintenanceRequestStatusRequest toSoapStatusRequest(
            final String partnerRequestId) {

        final GetMaintenanceRequestStatusRequest request =
                new GetMaintenanceRequestStatusRequest();
        request.setPartnerRequestId(partnerRequestId);
        return request;
    }

    // -------------------------------------------------------------------------

    private XMLGregorianCalendar toXmlDateTime(final Instant instant) {
        try {
            final GregorianCalendar cal =
                    new GregorianCalendar(TimeZone.getTimeZone(ZoneOffset.UTC));
            cal.setTimeInMillis(instant.toEpochMilli());
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(cal);
        } catch (DatatypeConfigurationException e) {
            throw new IllegalStateException(
                    "Impossible de convertir Instant en XMLGregorianCalendar", e);
        }
    }
}
