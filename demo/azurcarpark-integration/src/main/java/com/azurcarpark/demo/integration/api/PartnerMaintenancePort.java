package com.azurcarpark.demo.integration.api;

import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestResult;
import com.azurcarpark.demo.integration.application.result.MaintenanceRequestStatusResult;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;

/**
 * Contrat interne d'intégration pour la gestion des demandes de maintenance partenaire.
 *
 * <p>Cette interface est le <strong>seul point d'accès</strong> au module
 * {@code azurcarpark-integration} depuis le reste de l'application. Elle masque
 * totalement l'implémentation SOAP sous-jacente (classes générées, binding CXF, etc.).
 *
 * <p>Chaque partenaire de maintenance dispose de sa propre implémentation :
 * <ul>
 *   <li>AAM — Azur Access Maintenance : implémenté en P2.043.</li>
 *   <li>Tout futur prestataire : ajouter une implémentation dans {@code infrastructure.soap.}.</li>
 * </ul>
 *
 * <p>Le modèle d'échange ({@link MaintenanceRequestCommand}, {@link MaintenanceRequestResult},
 * {@link MaintenanceRequestStatusResult}) est stable et indépendant du contrat WSDL.
 */
public interface PartnerMaintenancePort {

    /**
     * Crée une demande d'intervention auprès du partenaire de maintenance.
     *
     * @param command les données de la demande (site, barrière, type d'incident, criticité)
     * @return le résultat contenant l'identifiant partenaire et le statut initial
     * @throws PartnerMaintenanceFault si le partenaire retourne une fault SOAP structurante
     */
    MaintenanceRequestResult createMaintenanceRequest(MaintenanceRequestCommand command)
            throws PartnerMaintenanceFault;

    /**
     * Consulte le statut courant d'une demande d'intervention.
     *
     * @param partnerRequestId l'identifiant de demande attribué par le partenaire
     * @return le statut courant avec les informations de suivi
     * @throws PartnerMaintenanceFault si le partenaire retourne une fault SOAP structurante
     */
    MaintenanceRequestStatusResult getMaintenanceRequestStatus(String partnerRequestId)
            throws PartnerMaintenanceFault;
}

