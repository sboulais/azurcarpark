# Mapping SOAP partenaire — azurcarpark

## 1. Objet

Ce document décrit la logique de mapping champ par champ entre le **modèle interne**
de l'application (`application/command/`, `application/result/`, `application/model/`)
et les **objets SOAP générés** depuis le WSDL (`infrastructure/soap/aam/generated/`).

Référence contractuelle : [`partner-soap-contract.md`](partner-soap-contract.md).

---

## 2. Principes d'architecture

Le module `azurcarpark-integration` respecte la règle suivante :

```
Couche métier
    ↓  MaintenanceRequestCommand  (incidentType: MaintenanceIncidentType, severity: MaintenanceSeverity)
AamMaintenanceSoapRequestMapper
    ↓  CreateMaintenanceRequestRequest  (incidentType: IncidentType SOAP, severity: Severity SOAP)
Port SOAP AAM
    ↓  CreateMaintenanceRequestResponse (status: MaintenanceStatus SOAP)
AamMaintenanceSoapResponseMapper
    ↓  MaintenanceRequestResult  (status: MaintenanceRequestStatus)
Couche métier
```

**Règle clé** : la couche métier ne connaît jamais les classes du package
`infrastructure.soap.aam.generated`. Seul `api/PartnerMaintenancePort` est exposé.

---

## 3. Enums internes ↔ enums SOAP

Les enums applicatifs (package `application/model/`) ont des noms identiques aux
valeurs SOAP correspondantes. La conversion s'effectue donc sans table de correspondance :

| Enum interne | Enum SOAP AAM | Méthode de conversion |
|---|---|---|
| `MaintenanceIncidentType` | `IncidentType` | `IncidentType.fromValue(internalEnum.name())` |
| `MaintenanceSeverity` | `Severity` | `Severity.fromValue(internalEnum.name())` |
| `MaintenanceRequestStatus` | `MaintenanceStatus` | `MaintenanceRequestStatus.valueOf(soapEnum.name())` |

> **Pour tout futur partenaire** : si ses valeurs d'enum diffèrent du vocabulaire interne,
> le mapper du nouveau partenaire doit implémenter une table de correspondance explicite.
> Les enums internes (`MaintenanceIncidentType`, etc.) sont le contrat **stable** ;
> ils ne doivent pas être modifiés pour s'adapter à un partenaire.

---

## 4. Mapping `createMaintenanceRequest`

### 4.1 Requête : `MaintenanceRequestCommand` → `CreateMaintenanceRequestRequest`

| Champ interne                          | Type interne                  | Champ SOAP               | Type SOAP         | Règle de mapping |
|----------------------------------------|-------------------------------|--------------------------|-------------------|------------------|
| `parkingSiteCode`                      | `String`                      | `parkingSiteCode`        | `xsd:string`      | Passage direct   |
| `barrierCode`                          | `String`                      | `barrierCode`            | `xsd:string`      | Passage direct   |
| `incidentType`                         | `MaintenanceIncidentType`     | `incidentType`           | `IncidentType`    | `IncidentType.fromValue(cmd.incidentType().name())` |
| `severity`                             | `MaintenanceSeverity`         | `severity`               | `Severity`        | `Severity.fromValue(cmd.severity().name())` |
| `description`                          | `String` (nullable)           | `description`            | `xsd:string` (opt)| Passage direct — `null` si absent |
| `reportedAt`                           | `Instant`                     | `reportedAt`             | `xsd:dateTime`    | `Instant` → `XMLGregorianCalendar` UTC (voir §6) |

### 4.2 Réponse : `CreateMaintenanceRequestResponse` → `MaintenanceRequestResult`

| Champ SOAP               | Type SOAP                  | Champ interne          | Type interne              | Règle de mapping |
|--------------------------|----------------------------|------------------------|---------------------------|------------------|
| `partnerRequestId`       | `xsd:string`               | `partnerRequestId`     | `String`                  | Passage direct   |
| `status`                 | `MaintenanceStatus`        | `status`               | `MaintenanceRequestStatus`| `MaintenanceRequestStatus.valueOf(soapStatus.name())` |
| `estimatedResponseAt`    | `xsd:dateTime` (opt)       | `estimatedResponseAt`  | `Instant` (nullable)      | `XMLGregorianCalendar` → `Instant` (voir §6) — `null` si absent |

---

## 5. Mapping `getMaintenanceRequestStatus`

### 5.1 Requête : `String partnerRequestId` → `GetMaintenanceRequestStatusRequest`

| Paramètre interne   | Type       | Champ SOAP            | Type SOAP    | Règle de mapping |
|---------------------|------------|-----------------------|--------------|------------------|
| `partnerRequestId`  | `String`   | `partnerRequestId`    | `xsd:string` | Passage direct   |

### 5.2 Réponse : `GetMaintenanceRequestStatusResponse` → `MaintenanceRequestStatusResult`

| Champ SOAP          | Type SOAP                  | Champ interne       | Type interne              | Règle de mapping |
|---------------------|----------------------------|---------------------|---------------------------|------------------|
| `partnerRequestId`  | `xsd:string`               | `partnerRequestId`  | `String`                  | Passage direct   |
| `status`            | `MaintenanceStatus`        | `status`            | `MaintenanceRequestStatus`| `MaintenanceRequestStatus.valueOf(soapStatus.name())` |
| `updatedAt`         | `xsd:dateTime`             | `updatedAt`         | `Instant`                 | `XMLGregorianCalendar` → `Instant` (voir §6) |
| `technicianName`    | `xsd:string` (opt)         | `technicianName`    | `String` (nullable)       | Passage direct — `null` si absent |
| `resolutionNotes`   | `xsd:string` (opt)         | `resolutionNotes`   | `String` (nullable)       | Passage direct — `null` si absent |

---

## 6. Mapping `MaintenanceFault`

### 6.1 Chaîne de conversion des faults

Les deux opérations peuvent lever `MaintenanceFaultMessage`. La chaîne de conversion complète est :

```
MaintenanceFaultMessage     (SOAP, généré)        — exception JAX-WS capturée dans l'adaptateur
        ↓  e.getFaultInfo()
MaintenanceFault            (SOAP, généré)        — détail structuré de la fault SOAP
        ↓  AamMaintenanceSoapResponseMapper.toFault(soapFault)
PartnerMaintenanceFault     (infrastructure)      — exception vérifiée propagée par PartnerMaintenancePort
        ↓  PartnerMaintenanceError.from(fault)
PartnerMaintenanceError     (application/model)   — record immuable utilisable pour logs et audit (P2.044)
```

### 6.2 Mapping `MaintenanceFault` → `PartnerMaintenanceFault`

| Champ SOAP FAULT   | Type SOAP         | Champ interne       | Type interne | Règle de mapping |
|--------------------|-------------------|---------------------|--------------|------------------|
| `faultCode`        | `FaultCode`       | `faultCode`         | `String`     | `soapFault.getFaultCode().value()` |
| `faultMessage`     | `xsd:string`      | `faultMessage`      | `String`     | Passage direct   |

> Le `faultCode` est conservé en `String` dans `PartnerMaintenanceFault` (pas d'enum interne)
> car il est destiné à être loggé ou propagé tel quel, sans logique métier.

### 6.3 Mapping `PartnerMaintenanceFault` → `PartnerMaintenanceError`

| Champ `PartnerMaintenanceFault` | Champ `PartnerMaintenanceError` | Règle |
|---------------------------------|---------------------------------|-------|
| `faultCode()`                   | `errorCode`                     | Passage direct |
| `faultMessage()`                | `errorMessage`                  | Passage direct |

```java
// Dans l'adaptateur AAM (P2.043)
} catch (MaintenanceFaultMessage e) {
    PartnerMaintenanceFault fault = responseMapper.toFault(e.getFaultInfo());
    // Conversion en record applicatif pour journalisation / audit
    PartnerMaintenanceError error = PartnerMaintenanceError.from(fault);
    // ... log, audit, puis propager
    throw fault;
}
```

### 6.4 Codes de fault connus — table de référence

| `FaultCode` SOAP    | `errorCode` applicatif | Cause                                             | Action recommandée (P2.043) |
|---------------------|------------------------|---------------------------------------------------|-----------------------------|
| `INVALID_REQUEST`   | `INVALID_REQUEST`      | Requête mal formée ou champ obligatoire manquant  | Ne pas rejouer — corriger la commande |
| `UNKNOWN_EQUIPMENT` | `UNKNOWN_EQUIPMENT`    | Barrière ou site inconnu du système AAM           | Vérifier le référentiel — ne pas rejouer |
| `DUPLICATE_REQUEST` | `DUPLICATE_REQUEST`    | Demande déjà en cours pour cet équipement         | Consulter le statut existant |
| `SERVICE_UNAVAILABLE` | `SERVICE_UNAVAILABLE` | Service AAM temporairement indisponible          | Retry avec back-off (P2.043) |
| `TECHNICAL_ERROR`   | `TECHNICAL_ERROR`      | Erreur technique générique côté AAM              | Retry limité (P2.043) |

---

## 7. Conversions temporelles

### `Instant` → `XMLGregorianCalendar` (requête)

```java
GregorianCalendar cal = new GregorianCalendar(TimeZone.getTimeZone(ZoneOffset.UTC));
cal.setTimeInMillis(instant.toEpochMilli());
XMLGregorianCalendar xmlCal = DatatypeFactory.newInstance().newXMLGregorianCalendar(cal);
```

- Le calendrier est créé en **UTC** pour assurer la portabilité des échanges.
- `DatatypeConfigurationException` est wrappée en `IllegalStateException` (ne peut pas survenir en pratique).

### `XMLGregorianCalendar` → `Instant` (réponse)

```java
Instant instant = xmlGregorianCalendar.toGregorianCalendar().toInstant();
```

- Les champs optionnels (`estimatedResponseAt`) sont testés null avant conversion.
- La timezone d'origine du partenaire est préservée par `toInstant()`.

---

## 8. Procédure de régénération des artefacts AAM

À exécuter après toute modification du WSDL
(`azurcarpark-integration/src/main/resources/wsdl/aam-maintenance.wsdl`) :

```powershell
# 1. Régénérer les sources Java depuis le WSDL
./mvnw generate-sources -pl azurcarpark-integration

# 2. Vérifier les classes générées
Get-ChildItem azurcarpark-integration/target/generated-sources/cxf/ -Recurse -Filter "*.java"

# 3. Vérifier que le build et les tests passent
./mvnw clean test -pl azurcarpark-integration -DskipITs
```

**Règles impératives** :
- Ne **jamais** modifier les fichiers du package `generated/` — ils sont régénérés à chaque build.
- Les classes générées sont dans `target/generated-sources/cxf/` (non committé) — Maven les
  ajoute automatiquement au classpath via le plugin `cxf-codegen`.
- Si un type SOAP est renommé ou supprimé dans le WSDL, mettre à jour les mappers correspondants
  (`AamMaintenanceSoapRequestMapper`, `AamMaintenanceSoapResponseMapper`) et leurs tests.
- Si de nouveaux statuts ou types sont ajoutés au WSDL AAM, vérifier leur correspondance
  avec les enums internes (`MaintenanceIncidentType`, `MaintenanceSeverity`,
  `MaintenanceRequestStatus`) — les mettre à jour si nécessaire.

---

## 9. Ajout d'un nouveau partenaire de maintenance

Pour intégrer un nouveau partenaire (ex. `XYZ Maintenance`), créer :

```text
azurcarpark-integration/src/main/resources/wsdl/
    xyz-maintenance.wsdl                           ← WSDL du partenaire

azurcarpark-integration/src/main/java/com/azurcarpark/demo/integration/
└── infrastructure/
    └── soap/
        └── xyz/
            ├── generated/                          ← classes générées (target/, non committé)
            └── mapper/
                ├── XyzMaintenanceSoapRequestMapper.java
                └── XyzMaintenanceSoapResponseMapper.java
```

Configurer un bloc `<wsdlOption>` supplémentaire dans le `cxf-codegen-plugin` du `pom.xml` :

```xml
<wsdlOption>
    <wsdl>${project.basedir}/src/main/resources/wsdl/xyz-maintenance.wsdl</wsdl>
    <packagenames>
        <packagename>
            com.azurcarpark.demo.integration.infrastructure.soap.xyz.generated
        </packagename>
    </packagenames>
    <extraargs>
        <extraarg>-wsdlLocation</extraarg>
        <extraarg>classpath:wsdl/xyz-maintenance.wsdl</extraarg>
    </extraargs>
</wsdlOption>
```

Créer une classe `XyzMaintenanceAdapter` dans `infrastructure/soap/xyz/` qui implémente
`PartnerMaintenancePort` — même principe que l'adaptateur AAM (P2.043).

