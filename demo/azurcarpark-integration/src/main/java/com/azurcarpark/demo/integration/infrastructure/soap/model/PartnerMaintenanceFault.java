package com.azurcarpark.demo.integration.infrastructure.soap.model;

/**
 * Fault SOAP partenaire traduit en modèle interne stable.
 *
 * <p>Cette exception encapsule les informations d'une fault SOAP retournée par
 * n'importe quel partenaire de maintenance. Elle est le seul type d'exception
 * métier déclaré dans le contrat {@code PartnerMaintenancePort} : le reste de
 * l'application ne manipule jamais les classes SOAP générées directement.
 *
 * <p>Codes de fault AAM possibles (cf. WSDL {@code FaultCode}) :
 * <ul>
 *   <li>{@code INVALID_REQUEST}    — requête mal formée ou champ obligatoire manquant</li>
 *   <li>{@code UNKNOWN_EQUIPMENT}  — barrière ou site de parking inconnu du partenaire</li>
 *   <li>{@code DUPLICATE_REQUEST}  — demande déjà enregistrée pour cet équipement</li>
 *   <li>{@code SERVICE_UNAVAILABLE}— service partenaire temporairement indisponible</li>
 *   <li>{@code TECHNICAL_ERROR}    — erreur technique générique côté partenaire</li>
 * </ul>
 */
public class PartnerMaintenanceFault extends Exception {

    private final String faultCode;
    private final String faultMessage;

    public PartnerMaintenanceFault(final String faultCode, final String faultMessage) {
        super(faultMessage);
        this.faultCode = faultCode;
        this.faultMessage = faultMessage;
    }

    /**
     * Code structurant de la fault (valeur de l'enum {@code FaultCode} côté SOAP).
     */
    public String faultCode() {
        return faultCode;
    }

    /**
     * Message descriptif fourni par le partenaire.
     */
    public String faultMessage() {
        return faultMessage;
    }
}

