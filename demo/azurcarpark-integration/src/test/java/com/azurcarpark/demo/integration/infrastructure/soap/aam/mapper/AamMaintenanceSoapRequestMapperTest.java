package com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper;

import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.model.MaintenanceIncidentType;
import com.azurcarpark.demo.integration.application.model.MaintenanceSeverity;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.CreateMaintenanceRequestRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.GetMaintenanceRequestStatusRequest;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.IncidentType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests unitaires de {@link AamMaintenanceSoapRequestMapper}.
 *
 * Instanciation directe, sans contexte Spring.
 */
class AamMaintenanceSoapRequestMapperTest {

    private AamMaintenanceSoapRequestMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new AamMaintenanceSoapRequestMapper();
    }

    // --- toSoapCreateRequest ---

    @Test
    @DisplayName("doit mapper tous les champs obligatoires d'une commande vers la requête SOAP")
    void shouldMapAllMandatoryFieldsToSoapCreateRequest() {
        final var command = new MaintenanceRequestCommand(
                "SITE-NI-01",
                "BARRIER-A3",
                MaintenanceIncidentType.BARRIER_STUCK_OPEN,
                MaintenanceSeverity.HIGH,
                "La barrière est bloquée en position ouverte.",
                Instant.parse("2026-04-09T08:00:00Z")
        );

        final CreateMaintenanceRequestRequest request = mapper.toSoapCreateRequest(command);

        assertThat(request.getParkingSiteCode()).isEqualTo("SITE-NI-01");
        assertThat(request.getBarrierCode()).isEqualTo("BARRIER-A3");
        assertThat(request.getIncidentType()).isEqualTo(IncidentType.BARRIER_STUCK_OPEN);
        assertThat(request.getSeverity()).isEqualTo(Severity.HIGH);
        assertThat(request.getDescription()).isEqualTo("La barrière est bloquée en position ouverte.");
        assertThat(request.getReportedAt()).isNotNull();
    }

    @Test
    @DisplayName("doit mapper une description nulle (champ optionnel dans le WSDL)")
    void shouldMapNullDescriptionToSoapCreateRequest() {
        final var command = new MaintenanceRequestCommand(
                "SITE-NI-02", "BARRIER-B1",
                MaintenanceIncidentType.SENSOR_FAILURE, MaintenanceSeverity.MEDIUM,
                null, Instant.now()
        );

        final CreateMaintenanceRequestRequest request = mapper.toSoapCreateRequest(command);

        assertThat(request.getDescription()).isNull();
    }

    @Test
    @DisplayName("doit convertir correctement l'Instant en XMLGregorianCalendar UTC")
    void shouldConvertInstantToXmlDateTime() {
        final Instant reportedAt = Instant.parse("2026-04-09T10:30:00Z");
        final var command = new MaintenanceRequestCommand(
                "SITE-NI-03", "BARRIER-C2",
                MaintenanceIncidentType.BARRIER_DAMAGED, MaintenanceSeverity.CRITICAL,
                null, reportedAt
        );

        final CreateMaintenanceRequestRequest request = mapper.toSoapCreateRequest(command);

        // L'XMLGregorianCalendar doit représenter le même instant
        final long mappedMillis = request.getReportedAt()
                .toGregorianCalendar().getTimeInMillis();
        assertThat(mappedMillis).isEqualTo(reportedAt.toEpochMilli());
    }

    @Test
    @DisplayName("doit mapper tous les types d'incident vers les valeurs SOAP correspondantes")
    void shouldMapAllIncidentTypesToSoapValues() {
        for (final MaintenanceIncidentType incidentType : MaintenanceIncidentType.values()) {
            final var command = new MaintenanceRequestCommand(
                    "SITE-NI-01", "BARRIER-A1", incidentType, MaintenanceSeverity.LOW,
                    null, Instant.now()
            );
            final CreateMaintenanceRequestRequest request = mapper.toSoapCreateRequest(command);
            assertThat(request.getIncidentType().name()).isEqualTo(incidentType.name());
        }
    }

    @Test
    @DisplayName("doit mapper tous les niveaux de criticité vers les valeurs SOAP correspondantes")
    void shouldMapAllSeveritiesToSoapValues() {
        for (final MaintenanceSeverity severity : MaintenanceSeverity.values()) {
            final var command = new MaintenanceRequestCommand(
                    "SITE-NI-01", "BARRIER-A1",
                    MaintenanceIncidentType.OTHER, severity,
                    null, Instant.now()
            );
            final CreateMaintenanceRequestRequest request = mapper.toSoapCreateRequest(command);
            assertThat(request.getSeverity().name()).isEqualTo(severity.name());
        }
    }

    // --- toSoapStatusRequest ---

    @Test
    @DisplayName("doit mapper l'identifiant partenaire vers la requête SOAP de statut")
    void shouldMapPartnerRequestIdToSoapStatusRequest() {
        final GetMaintenanceRequestStatusRequest request =
                mapper.toSoapStatusRequest("AAM-2026-04001");

        assertThat(request.getPartnerRequestId()).isEqualTo("AAM-2026-04001");
    }
}

