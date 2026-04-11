package com.azurcarpark.demo.integration.application.model;

import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;

/**
 * Représentation applicative immuable d'une erreur retournée par un partenaire de maintenance.
 *
 * <p>Ce record est le modèle interne stable de l'erreur partenaire dans la couche
 * {@code application/}. Il est **découplé** du mécanisme d'exception SOAP
 * ({@link PartnerMaintenanceFault}) afin de permettre :
 * <ul>
 *   <li>la propagation d'une erreur partenaire sous forme de donnée (et non d'exception),
 *       utile pour la journalisation et l'audit (P2.044) ;</li>
 *   <li>la sérialisation dans un contexte de log structuré ;</li>
 *   <li>le passage d'informations d'erreur à travers des couches sans manipulation
 *       d'exception.</li>
 * </ul>
 *
 * <p>Exemple de création depuis une {@link PartnerMaintenanceFault} :
 * <pre>{@code
 * PartnerMaintenanceError error = PartnerMaintenanceError.from(fault);
 * }</pre>
 *
 * @param errorCode    code structurant de l'erreur partenaire (ex. {@code "UNKNOWN_EQUIPMENT"})
 * @param errorMessage message descriptif fourni par le partenaire
 */
public record PartnerMaintenanceError(
        String errorCode,
        String errorMessage
) {

    /**
     * Crée un {@code PartnerMaintenanceError} depuis une {@link PartnerMaintenanceFault}.
     *
     * <p>Utiliser cette factory method dans les blocs {@code catch} de l'adaptateur
     * partenaire (implémenté en P2.043) pour convertir la fault en donnée applicative.
     *
     * @param fault la fault SOAP capturée
     * @return le record d'erreur applicatif correspondant
     */
    public static PartnerMaintenanceError from(final PartnerMaintenanceFault fault) {
        return new PartnerMaintenanceError(fault.faultCode(), fault.faultMessage());
    }
}

