# Tests d'intégration du client SOAP AAM

Guide pratique pour écrire des tests d'intégration du client SOAP
`AamMaintenanceAdapter` dans le module `azurcarpark-integration`.

---

## Pourquoi un test d'intégration en plus des tests unitaires ?

Les tests unitaires existants (`AamMaintenanceAdapterTest`) mockent
`AamMaintenancePortType` au niveau Java — ils ne valident pas la pile CXF réelle.

Un test d'intégration avec WireMock couvre ce que les tests unitaires ne couvrent pas :

| Couche testée | Tests unitaires (Mockito) | Tests d'intégration (WireMock) |
|---|---|---|
| Logique métier (retry, gestion faults) | ✅ | ✅ |
| Sérialisation JAXB de la requête | ❌ | ✅ |
| Transport HTTP CXF | ❌ | ✅ |
| Header `Authorization: Basic ...` | ❌ | ✅ |
| Désérialisation JAXB de la réponse | ❌ | ✅ |
| Timeout CXF réel | ❌ | ✅ |

---

## Prérequis

### Dépendance WireMock

Ajouter dans `azurcarpark-integration/pom.xml` (scope `test`) :

```xml
<!-- Stub HTTP pour les tests d'intégration du client SOAP CXF -->
<dependency>
    <groupId>org.wiremock</groupId>
    <artifactId>wiremock</artifactId>
    <version>3.10.0</version>
    <scope>test</scope>
</dependency>
```

> WireMock 3.x requiert Java 11+ et est compatible Spring Boot 4 / Java 21.
> Il n'est **pas** dans le BOM Spring Boot — déclarer la version explicitement.

### Pas de Docker requis

WireMock est un serveur HTTP embarqué en mémoire. Ces tests s'exécutent avec
`./mvnw test -pl azurcarpark-integration` **sans Docker**, contrairement aux tests
Testcontainers de `azurcarpark-boot`.

---

## Structure de la classe de test

```java
package com.azurcarpark.demo.integration.infrastructure.soap.aam.client;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
// ... autres imports

/**
 * Tests d'intégration de {@link AamMaintenanceAdapter} avec WireMock.
 *
 * <p>Valide la pile CXF complète : sérialisation JAXB → HTTP → désérialisation.
 * Instanciation directe — aucun contexte Spring, aucune base de données.
 */
@WireMockTest                       // démarre un serveur HTTP sur port aléatoire
class AamMaintenanceSoapWireMockTest {

    private static final String SOAP_NS =
            "http://services.azur-access-maintenance.fr/maintenance/v1";

    private AamMaintenanceAdapter adapter;

    @BeforeEach
    void setUp(final WireMockRuntimeInfo wm) {
        // --- Propriétés pointant sur le serveur WireMock local ---
        final AamSoapProperties props = new AamSoapProperties();
        props.setEndpointUrl("http://localhost:" + wm.getHttpPort() + "/maintenance/v1");
        props.setUsername("azurcarpark-test");
        props.setPassword("secret-test");
        props.setConnectTimeoutMs(3000L);
        props.setReceiveTimeoutMs(5000L);
        props.setMaxRetries(0);      // pas de retry par défaut en test
        props.setRetryDelayMs(0L);

        // --- Proxy CXF réel (toute la pile HTTP + JAXB) ---
        final AamMaintenancePortType port =
                new AamSoapClientConfig().aamMaintenancePort(props);

        adapter = new AamMaintenanceAdapter(
                port,
                new AamMaintenanceSoapRequestMapper(),
                new AamMaintenanceSoapResponseMapper(),
                mock(SoapExchangeLogger.class),   // journalisation non testée ici
                props);
    }
}
```

> **`@WireMockTest`** (sans argument) utilise un port aléatoire. Évite les conflits de port en
> environnement CI. `WireMockRuntimeInfo` est injecté par JUnit 5 dans les méthodes `@BeforeEach`
> et dans les méthodes `@Test`.

---

## Format des enveloppes SOAP de stub

### Namespace et binding

| Paramètre | Valeur |
|---|---|
| Namespace | `http://services.azur-access-maintenance.fr/maintenance/v1` |
| Style | Document / Literal |
| Protocole | SOAP 1.1 (`soap:Envelope`) |
| `elementFormDefault` | `UNQUALIFIED` — seul l'élément racine porte le namespace, les enfants sont non qualifiés |

### SOAPAction attendu par CXF

CXF envoie le header HTTP `SOAPAction` avec les valeurs suivantes :

| Opération | SOAPAction |
|---|---|
| `createMaintenanceRequest` | `http://services.azur-access-maintenance.fr/maintenance/v1/createMaintenanceRequest` |
| `getMaintenanceRequestStatus` | `http://services.azur-access-maintenance.fr/maintenance/v1/getMaintenanceRequestStatus` |

Utilisez `equalTo("\"<valeur>\"")` dans le matcher WireMock (CXF entoure la valeur de
guillemets doubles dans le header).

### Réponse nominale — `createMaintenanceRequest`

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
    <soap:Body>
        <ns:CreateMaintenanceRequestResponse
                xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
            <partnerRequestId>AAM-2026-04001</partnerRequestId>
            <status>PENDING</status>
        </ns:CreateMaintenanceRequestResponse>
    </soap:Body>
</soap:Envelope>
```

### Réponse nominale — `getMaintenanceRequestStatus`

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
    <soap:Body>
        <ns:GetMaintenanceRequestStatusResponse
                xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
            <partnerRequestId>AAM-2026-04001</partnerRequestId>
            <status>IN_PROGRESS</status>
            <updatedAt>2026-04-10T09:30:00Z</updatedAt>
            <technicianName>Jean Dupont</technicianName>
        </ns:GetMaintenanceRequestStatusResponse>
    </soap:Body>
</soap:Envelope>
```

### Fault SOAP — format CXF (SOAP 1.1)

CXF attend la fault dans `<soap:Fault>/<detail>`. Le détail porte l'élément
`MaintenanceFault` du namespace AAM.

```xml
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
    <soap:Body>
        <soap:Fault>
            <faultcode>soap:Server</faultcode>
            <faultstring>UNKNOWN_EQUIPMENT</faultstring>
            <detail>
                <ns:MaintenanceFault
                        xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                    <faultCode>UNKNOWN_EQUIPMENT</faultCode>
                    <faultMessage>Barrière inconnue : BARRIER-A3</faultMessage>
                </ns:MaintenanceFault>
            </detail>
        </soap:Fault>
    </soap:Body>
</soap:Envelope>
```

> **HTTP status** : même sur fault SOAP, retourner **200** — CXF interprète le
> `<soap:Fault>` dans le body. Retourner 500 cause une `WebServiceException` au lieu
> d'une `MaintenanceFaultMessage`.

---

## Exemples complets

### Utilitaire — commande de test réutilisable

```java
private static MaintenanceRequestCommand sampleCommand() {
    return new MaintenanceRequestCommand(
            "SITE-NI-01",
            "BARRIER-A3",
            MaintenanceIncidentType.BARRIER_STUCK_OPEN,
            MaintenanceSeverity.HIGH,
            "Barrière bloquée en position ouverte.",
            Instant.parse("2026-04-10T08:00:00Z"));
}
```

---

### 1. Flux nominal — `createMaintenanceRequest`

```java
@Test
@DisplayName("createMaintenanceRequest — flux nominal : retourne le résultat mappé")
void createMaintenanceRequest_nominalFlow() throws Exception {
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .withHeader("SOAPAction",
                    equalTo("\"http://services.azur-access-maintenance.fr/maintenance/v1/createMaintenanceRequest\""))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody("""
                            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                                <soap:Body>
                                    <ns:CreateMaintenanceRequestResponse
                                            xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                                        <partnerRequestId>AAM-2026-04001</partnerRequestId>
                                        <status>PENDING</status>
                                    </ns:CreateMaintenanceRequestResponse>
                                </soap:Body>
                            </soap:Envelope>
                            """)));

    final MaintenanceRequestResult result = adapter.createMaintenanceRequest(sampleCommand());

    assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04001");
    assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.PENDING);
    assertThat(result.estimatedResponseAt()).isNull();
}
```

---

### 2. Flux nominal — `getMaintenanceRequestStatus`

```java
@Test
@DisplayName("getMaintenanceRequestStatus — flux nominal : retourne le statut mappé")
void getMaintenanceRequestStatus_nominalFlow() throws Exception {
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .withHeader("SOAPAction",
                    equalTo("\"http://services.azur-access-maintenance.fr/maintenance/v1/getMaintenanceRequestStatus\""))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody("""
                            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                                <soap:Body>
                                    <ns:GetMaintenanceRequestStatusResponse
                                            xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                                        <partnerRequestId>AAM-2026-04001</partnerRequestId>
                                        <status>IN_PROGRESS</status>
                                        <updatedAt>2026-04-10T09:30:00Z</updatedAt>
                                        <technicianName>Jean Dupont</technicianName>
                                    </ns:GetMaintenanceRequestStatusResponse>
                                </soap:Body>
                            </soap:Envelope>
                            """)));

    final MaintenanceRequestStatusResult result =
            adapter.getMaintenanceRequestStatus("AAM-2026-04001");

    assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04001");
    assertThat(result.status()).isEqualTo(MaintenanceRequestStatus.IN_PROGRESS);
    assertThat(result.technicianName()).isEqualTo("Jean Dupont");
}
```

---

### 3. Fault non retryable — `UNKNOWN_EQUIPMENT`

```java
@Test
@DisplayName("createMaintenanceRequest — UNKNOWN_EQUIPMENT : PartnerMaintenanceFault immédiate")
void createMaintenanceRequest_unknownEquipmentFault() {
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .willReturn(aResponse()
                    .withStatus(200)   // SOAP fault = toujours 200 en SOAP 1.1
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody("""
                            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                                <soap:Body>
                                    <soap:Fault>
                                        <faultcode>soap:Server</faultcode>
                                        <faultstring>UNKNOWN_EQUIPMENT</faultstring>
                                        <detail>
                                            <ns:MaintenanceFault
                                                    xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                                                <faultCode>UNKNOWN_EQUIPMENT</faultCode>
                                                <faultMessage>Barrière inconnue : BARRIER-A3</faultMessage>
                                            </ns:MaintenanceFault>
                                        </detail>
                                    </soap:Fault>
                                </soap:Body>
                            </soap:Envelope>
                            """)));

    assertThatThrownBy(() -> adapter.createMaintenanceRequest(sampleCommand()))
            .isInstanceOf(PartnerMaintenanceFault.class)
            .extracting(e -> ((PartnerMaintenanceFault) e).faultCode())
            .isEqualTo("UNKNOWN_EQUIPMENT");

    // 1 seul appel HTTP — pas de retry sur fault fonctionnelle
    verify(1, postRequestedFor(urlEqualTo("/maintenance/v1")));
}
```

---

### 4. Fault retryable puis succès — `SERVICE_UNAVAILABLE`

Ce test vérifie que la politique de retry est bien câblée dans la pile CXF réelle,
pas seulement au niveau Java. Configurer `maxRetries(2)` dans le `setUp` du test
ou recréer l'adaptateur localement.

```java
@Test
@DisplayName("createMaintenanceRequest — SERVICE_UNAVAILABLE puis succès : 2 appels HTTP")
void createMaintenanceRequest_retryOnServiceUnavailable_thenSuccess() throws Exception {
    // props avec maxRetries=1 pour ce test
    final AamSoapProperties retryProps = buildProps(wm, 1);
    final AamMaintenanceAdapter retryAdapter = buildAdapter(retryProps);

    // 1ère réponse : fault SERVICE_UNAVAILABLE
    // 2ème réponse : succès
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .inScenario("retry")
            .whenScenarioStateIs(STARTED)
            .willReturn(soapFaultResponse("SERVICE_UNAVAILABLE", "Service indisponible"))
            .willSetStateTo("after-failure"));

    stubFor(post(urlEqualTo("/maintenance/v1"))
            .inScenario("retry")
            .whenScenarioStateIs("after-failure")
            .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody(createOkResponse("AAM-2026-04001", "PENDING"))));

    final MaintenanceRequestResult result = retryAdapter.createMaintenanceRequest(sampleCommand());

    assertThat(result.partnerRequestId()).isEqualTo("AAM-2026-04001");
    verify(2, postRequestedFor(urlEqualTo("/maintenance/v1")));
}
```

---

### 5. Erreur réseau (connexion refusée)

Pour tester une `WebServiceException`, pointer le client sur un port fermé — sans WireMock stub.

```java
@Test
@DisplayName("createMaintenanceRequest — port fermé → TechnicalException après retry")
void createMaintenanceRequest_connectionRefused_throwsTechnicalException(
        final WireMockRuntimeInfo wm) {
    // Port fermé : utiliser un port non écouté (ex. celui de WireMock + 1)
    final AamSoapProperties badProps = new AamSoapProperties();
    badProps.setEndpointUrl("http://localhost:" + (wm.getHttpPort() + 1) + "/maintenance/v1");
    badProps.setUsername("u");
    badProps.setPassword("p");
    badProps.setConnectTimeoutMs(500L);   // timeout court pour le test
    badProps.setReceiveTimeoutMs(500L);
    badProps.setMaxRetries(1);
    badProps.setRetryDelayMs(0L);

    final AamMaintenanceAdapter badAdapter = buildAdapter(badProps);

    assertThatThrownBy(() -> badAdapter.createMaintenanceRequest(sampleCommand()))
            .isInstanceOf(TechnicalException.class)
            .extracting(e -> ((TechnicalException) e).getErrorCode())
            .isEqualTo(ErrorCode.PARTNER_SOAP_ERROR);
}
```

---

### 6. Vérification du header `Authorization`

Valide que le proxy CXF transmet bien le header Basic Auth sans le logguer.

```java
@Test
@DisplayName("createMaintenanceRequest — doit envoyer le header Authorization Basic")
void createMaintenanceRequest_shouldSendBasicAuthHeader() throws Exception {
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody(createOkResponse("AAM-001", "PENDING"))));

    adapter.createMaintenanceRequest(sampleCommand());

    // Le header doit être présent ; on ne vérifie pas la valeur en clair
    verify(postRequestedFor(urlEqualTo("/maintenance/v1"))
            .withHeader("Authorization", matching("Basic .+")));
}
```

> **Règle** : ne jamais `assertThat(header).isEqualTo("Basic YXp1cmNhcnBhcms...")` — les
> credentials en clair ne doivent pas apparaître dans les assertions de test.

---

### 7. Vérification du corps de la requête SOAP sortante

Valide que la requête est correctement sérialisée par CXF + JAXB.

```java
@Test
@DisplayName("createMaintenanceRequest — doit envoyer les champs métier dans le corps SOAP")
void createMaintenanceRequest_shouldSendCorrectSoapBody() throws Exception {
    stubFor(post(urlEqualTo("/maintenance/v1"))
            .withRequestBody(containing("SITE-NI-01"))
            .withRequestBody(containing("BARRIER_STUCK_OPEN"))
            .withRequestBody(containing("HIGH"))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "text/xml; charset=utf-8")
                    .withBody(createOkResponse("AAM-001", "PENDING"))));

    final MaintenanceRequestResult result = adapter.createMaintenanceRequest(sampleCommand());

    assertThat(result).isNotNull();
    verify(1, postRequestedFor(urlEqualTo("/maintenance/v1")));
}
```

---

## Helpers recommandés dans la classe de test

```java
/** Construit des props pour un port WireMock donné. */
private AamSoapProperties buildProps(final WireMockRuntimeInfo wm, final int maxRetries) {
    final AamSoapProperties p = new AamSoapProperties();
    p.setEndpointUrl("http://localhost:" + wm.getHttpPort() + "/maintenance/v1");
    p.setUsername("azurcarpark-test");
    p.setPassword("secret-test");
    p.setConnectTimeoutMs(3000L);
    p.setReceiveTimeoutMs(5000L);
    p.setMaxRetries(maxRetries);
    p.setRetryDelayMs(0L);
    return p;
}

/** Construit un adaptateur complet. */
private AamMaintenanceAdapter buildAdapter(final AamSoapProperties props) {
    final AamMaintenancePortType port = new AamSoapClientConfig().aamMaintenancePort(props);
    return new AamMaintenanceAdapter(
            port,
            new AamMaintenanceSoapRequestMapper(),
            new AamMaintenanceSoapResponseMapper(),
            mock(SoapExchangeLogger.class),
            props);
}

/** Enveloppe SOAP de succès pour createMaintenanceRequest. */
private String createOkResponse(final String requestId, final String status) {
    return """
            <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                <soap:Body>
                    <ns:CreateMaintenanceRequestResponse
                            xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                        <partnerRequestId>%s</partnerRequestId>
                        <status>%s</status>
                    </ns:CreateMaintenanceRequestResponse>
                </soap:Body>
            </soap:Envelope>
            """.formatted(requestId, status);
}

/** Enveloppe SOAP de fault. */
private ResponseDefinitionBuilder soapFaultResponse(
        final String faultCode, final String faultMessage) {
    return aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "text/xml; charset=utf-8")
            .withBody("""
                    <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                        <soap:Body>
                            <soap:Fault>
                                <faultcode>soap:Server</faultcode>
                                <faultstring>%s</faultstring>
                                <detail>
                                    <ns:MaintenanceFault
                                            xmlns:ns="http://services.azur-access-maintenance.fr/maintenance/v1">
                                        <faultCode>%s</faultCode>
                                        <faultMessage>%s</faultMessage>
                                    </ns:MaintenanceFault>
                                </detail>
                            </soap:Fault>
                        </soap:Body>
                    </soap:Envelope>
                    """.formatted(faultCode, faultCode, faultMessage));
}
```

---

## Imports nécessaires

```java
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.azurcarpark.demo.common.error.ErrorCode;
import com.azurcarpark.demo.common.error.exception.TechnicalException;
import com.azurcarpark.demo.integration.application.command.MaintenanceRequestCommand;
import com.azurcarpark.demo.integration.application.model.*;
import com.azurcarpark.demo.integration.application.result.*;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.client.AamMaintenanceAdapter;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.config.*;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.generated.AamMaintenancePortType;
import com.azurcarpark.demo.integration.infrastructure.soap.aam.mapper.*;
import com.azurcarpark.demo.integration.infrastructure.soap.model.PartnerMaintenanceFault;
import com.azurcarpark.demo.integration.log.SoapExchangeLogger;
```

---

## Exécution

```powershell
# Lancer tous les tests du module integration (Surefire — sans Docker)
./mvnw test -pl azurcarpark-integration

# Lancer uniquement les tests WireMock
./mvnw test -pl azurcarpark-integration -Dtest="*WireMock*"
```

> Ces tests n'ont **pas** le suffixe `IntegrationTest` — ils s'exécutent avec Surefire,
> pas Failsafe. Le suffixe `IntegrationTest` est réservé aux tests Testcontainers
> (Docker requis) dans `azurcarpark-boot`.

---

## Points d'attention

### `elementFormDefault=UNQUALIFIED`

Le WSDL AAM utilise `elementFormDefault=UNQUALIFIED` (valeur par défaut XSD).
Dans les enveloppes de stub :
- l'élément **racine** porte le namespace : `xmlns:ns="..."`
- les **enfants** (`partnerRequestId`, `status`, etc.) sont **non qualifiés** (pas de préfixe `ns:`)

Exemple incorrect (ne sera pas désérialisé) :
```xml
<!-- FAUX — les enfants ne doivent pas porter le namespace -->
<ns:CreateMaintenanceRequestResponse xmlns:ns="...">
    <ns:partnerRequestId>AAM-001</ns:partnerRequestId>
</ns:CreateMaintenanceRequestResponse>
```

### Format SOAP 1.1 strict

Le WSDL utilise `soap:binding style="document"` avec `soap:body use="literal"`.
Ne pas mélanger avec SOAP 1.2 (`soap12:`).

### Pas de persistance du journal SOAP dans ces tests

`SoapExchangeLogger` est mocké — pour vérifier la journalisation sur appels réels,
utiliser un `ArgumentCaptor` sur le mock (même pattern que `AamMaintenanceAdapterTest`).

### Timeout CXF

Pour simuler un timeout, utiliser la directive `withFixedDelay` de WireMock :

```java
stubFor(post(urlEqualTo("/maintenance/v1"))
        .willReturn(aResponse()
                .withFixedDelay(6000)  // délai > receiveTimeoutMs (5000)
                .withStatus(200)));
```

→ CXF lève une `WebServiceException` capturée par l'adaptateur → `TechnicalException(PARTNER_SOAP_ERROR)`.

---

## Lien avec les autres tests existants

| Classe | Type | Outil | Ce qu'elle teste |
|---|---|---|---|
| `AamMaintenanceAdapterTest` | Unitaire | Mockito | Logique retry, gestion faults, journalisation |
| `AamSoapClientConfigTest` | Unitaire | Instanciation directe | Proxy CXF non null, type correct |
| `AamSoapPropertiesTest` | Unitaire | Instanciation directe | Getters/setters, valeurs par défaut |
| `AamMaintenanceMarshallingTest` | Unitaire | JAXB direct | Marshalling/unmarshalling des messages |
| `AamMaintenanceSoapWireMockTest` | Intégration | WireMock | Pile CXF complète HTTP + JAXB + auth |

