package com.azurcarpark.demo.integration.service;

/**
 * Contrat de la politique d'affectation du prestataire de maintenance.
 *
 * <p>La première implémentation ({@link DefaultPartnerAssignmentPolicy}) retourne
 * systématiquement {@code "AAM"} — premier prestataire de référence.
 * Toute future règle d'affectation (selon le site, le type d'équipement, etc.)
 * pourra être implémentée sans modifier ce contrat ni le service applicatif.
 */
public interface PartnerAssignmentPolicy {

    /**
     * Détermine le code du prestataire de maintenance à contacter pour un incident donné.
     *
     * @param parkingSiteCode code du site de parking concerné
     * @param equipmentCode   code de l'équipement en panne
     * @return code du prestataire cible (ex. {@code "AAM"})
     */
    String assignPartner(String parkingSiteCode, String equipmentCode);
}

