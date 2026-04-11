package com.azurcarpark.demo.integration.service;

import org.springframework.stereotype.Component;

/**
 * Politique d'affectation par défaut — retourne {@code "AAM"} pour tous les incidents.
 *
 * <p>AAM (Azur Access Maintenance) est le premier prestataire de référence.
 * Cette implémentation simple peut être remplacée ou surchargée ({@code @Primary})
 * lorsque de nouvelles règles d'affectation seront nécessaires (par site, par type
 * d'équipement, etc.) sans modifier {@link MaintenanceIncidentDeclarationService}.
 */
@Component
public class DefaultPartnerAssignmentPolicy implements PartnerAssignmentPolicy {

    /** Code du prestataire de référence pour la V1. */
    private static final String DEFAULT_PARTNER = "AAM";

    @Override
    public String assignPartner(final String parkingSiteCode, final String equipmentCode) {
        return DEFAULT_PARTNER;
    }
}

