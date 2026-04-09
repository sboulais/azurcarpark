package com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper;

import com.azurcarpark.demo.integration.application.model.MaintenanceRequestStatus;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestStatusResult;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusResponse;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.MaintenanceFault;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import org.springframework.stereotype.Component;

import javax.xml.datatype.XMLGregorianCalendar;
import java.time.Instant;

/**
 * Mapper AAM — transformation des objets SOAP générés (réponses + faults) vers le modèle interne.
 *
 * <p>Règles de mapping :
 * <ul>
 *   <li>{@code MaintenanceStatus} (enum SOAP) → {@link MaintenanceRequestStatus} via
 *       {@code MaintenanceRequestStatus.valueOf(soapStatus.name())} ; les noms d'enum sont
 *       identiques entre le WSDL AAM et le modèle interne.</li>
 *   <li>{@link XMLGregorianCalendar} → {@link Instant} via {@code toGregorianCalendar().toInstant()}.</li>
 *   <li>Les champs optionnels ({@code estimatedResponseAt}, {@code technicianName},
 *       {@code resolutionNotes}) sont mappés à {@code null} si absents dans la réponse SOAP.</li>
 *   <li>{@code FaultCode} (enum SOAP) → {@link String} via {@code value()} dans la fault.</li>
 * </ul>
 */
@Component
public class AamMaintenanceSoapResponseMapper {

    /**
     * Transforme une réponse SOAP {@code createMaintenanceRequest} en résultat interne.
     *
     * @param response la réponse SOAP d'AAM
     * @return le résultat interne avec le statut initial et l'identifiant partenaire
     */
    public MaintenanceRequestResult toCreateResult(
            final CreateMaintenanceRequestResponse response) {

        return new MaintenanceRequestResult(
                response.getPartnerRequestId(),
                MaintenanceRequestStatus.valueOf(response.getStatus().name()),
                toInstant(response.getEstimatedResponseAt())
        );
    }

    /**
     * Transforme une réponse SOAP {@code getMaintenanceRequestStatus} en résultat interne.
     *
     * @param response la réponse SOAP d'AAM
     * @return le résultat interne avec le statut courant et les informations de suivi
     */
    public MaintenanceRequestStatusResult toStatusResult(
            final GetMaintenanceRequestStatusResponse response) {

        return new MaintenanceRequestStatusResult(
                response.getPartnerRequestId(),
                MaintenanceRequestStatus.valueOf(response.getStatus().name()),
                toInstant(response.getUpdatedAt()),
                response.getTechnicianName(),
                response.getResolutionNotes()
        );
    }

    /**
     * Transforme le détail d'une fault SOAP AAM en exception interne.
     *
     * <p>À appeler dans le bloc {@code catch (MaintenanceFaultMessage e)} de l'adaptateur
     * AAM (implémenté en P2.043).
     *
     * @param soapFault le détail de la fault récupéré via {@code e.getFaultInfo()}
     * @return l'exception interne {@link PartnerMaintenanceFault} à propager
     */
    public PartnerMaintenanceFault toFault(final MaintenanceFault soapFault) {
        return new PartnerMaintenanceFault(
                soapFault.getFaultCode().value(),
                soapFault.getFaultMessage()
        );
    }

    // -------------------------------------------------------------------------

    private Instant toInstant(final XMLGregorianCalendar cal) {
        if (cal == null) {
            return null;
        }
        return cal.toGregorianCalendar().toInstant();
    }
}
