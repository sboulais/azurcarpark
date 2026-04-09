# Contrat SOAP partenaire — azurcarpark

## 1. Objet

Ce document décrit le contrat SOAP entre l'application **azurcarpark** et ses
partenaires de maintenance de barrières.

Il est la référence pour :
- l'implémentation des adaptateurs SOAP (P2.043) ;
- la compréhension des mappings internes (voir `partner-soap-mapping.md`) ;
- la régénération des artefacts Java depuis le WSDL.

---

## 2. Partenaire de référence — AAM

Le premier partenaire intégré est **AAM — Azur Access Maintenance**, prestataire
responsable des interventions techniques sur les barrières des parkings de la
métropole de Nice.

> **Principe d'extensibilité** : le contrat interne (`PartnerMaintenancePort`,
> `MaintenanceRequestCommand`, etc.) est **générique**. Tout futur prestataire de
> maintenance ajoute sa propre implémentation dans
> `infrastructure.soap.<partenaire>/` sans modifier le contrat interne.

---

## 3. Localisation du WSDL

```text
azurcarpark-integration/src/main/resources/wsdl/aam-maintenance.wsdl
```

Namespace cible : `http://services.azur-access-maintenance.fr/maintenance/v1`

### Régénérer les artefacts Java

```powershell
./mvnw generate-sources -pl azurcarpark-integration
```

Les classes générées sont produites dans :
```text
target/generated-sources/cxf/
  com/azurcarpark/demo/integration/infrastructure/soap/aam/generated/
```

> **Règle** : ne jamais modifier manuellement les fichiers du package `generated/`.

---

## 4. Opérations SOAP

### 4.1 `createMaintenanceRequest`

Déclare une panne de barrière auprès du partenaire.

**Requête** — `CreateMaintenanceRequestRequest` :

| Champ             | Type XSD              | Obligatoire | Description                                      |
|-------------------|-----------------------|-------------|--------------------------------------------------|
| `parkingSiteCode` | `xsd:string`          | Oui         | Code du site de parking (ex. `SITE-NI-01`)       |
| `barrierCode`     | `xsd:string`          | Oui         | Code de la barrière concernée (ex. `BARRIER-A3`) |
| `incidentType`    | `IncidentType` (enum) | Oui         | Type d'incident (voir §6)                        |
| `severity`        | `Severity` (enum)     | Oui         | Niveau de criticité (voir §6)                    |
| `description`     | `xsd:string`          | Non         | Description libre de l'incident                  |
| `reportedAt`      | `xsd:dateTime`        | Oui         | Horodatage de signalement (UTC recommandé)        |

**Réponse** — `CreateMaintenanceRequestResponse` :

| Champ                | Type XSD                  | Obligatoire | Description                             |
|----------------------|---------------------------|-------------|-----------------------------------------|
| `partnerRequestId`   | `xsd:string`              | Oui         | Identifiant attribué par AAM            |
| `status`             | `MaintenanceStatus` (enum)| Oui         | Statut initial (voir §6)                |
| `estimatedResponseAt`| `xsd:dateTime`            | Non         | Date estimée de première réponse        |

---

### 4.2 `getMaintenanceRequestStatus`

Consulte le statut courant d'une demande d'intervention.

**Requête** — `GetMaintenanceRequestStatusRequest` :

| Champ               | Type XSD     | Obligatoire | Description                         |
|---------------------|--------------|-------------|-------------------------------------|
| `partnerRequestId`  | `xsd:string` | Oui         | Identifiant retourné par AAM à la création |

**Réponse** — `GetMaintenanceRequestStatusResponse` :

| Champ               | Type XSD                  | Obligatoire | Description                           |
|---------------------|---------------------------|-------------|---------------------------------------|
| `partnerRequestId`  | `xsd:string`              | Oui         | Identifiant de la demande             |
| `status`            | `MaintenanceStatus` (enum)| Oui         | Statut courant (voir §6)              |
| `updatedAt`         | `xsd:dateTime`            | Oui         | Horodatage de la dernière mise à jour |
| `technicianName`    | `xsd:string`              | Non         | Nom du technicien affecté             |
| `resolutionNotes`   | `xsd:string`              | Non         | Notes de résolution (demande terminée)|

---

## 5. Fault SOAP

Les deux opérations peuvent lever une fault `MaintenanceFault` :

**Structure** — `MaintenanceFault` :

| Champ          | Type XSD           | Obligatoire | Description                      |
|----------------|--------------------|-------------|----------------------------------|
| `faultCode`    | `FaultCode` (enum) | Oui         | Code structurant de l'erreur     |
| `faultMessage` | `xsd:string`       | Oui         | Message descriptif du partenaire |

---

## 6. Types énumérés

### `IncidentType`

| Valeur               | Description                    |
|----------------------|--------------------------------|
| `BARRIER_STUCK_OPEN` | Barrière bloquée en position ouverte |
| `BARRIER_STUCK_CLOSED`| Barrière bloquée en position fermée |
| `BARRIER_DAMAGED`    | Barrière physiquement endommagée |
| `SENSOR_FAILURE`     | Panne de capteur                |
| `OTHER`              | Autre type d'incident           |

### `Severity`

| Valeur     | Description                          |
|------------|--------------------------------------|
| `LOW`      | Incident mineur, pas d'urgence       |
| `MEDIUM`   | Impact limité, intervention planifiée|
| `HIGH`     | Impact fort, intervention prioritaire|
| `CRITICAL` | Blocage total, intervention immédiate|

### `MaintenanceStatus`

| Valeur        | Description                                  |
|---------------|----------------------------------------------|
| `PENDING`     | Demande reçue, en attente de traitement      |
| `ACCEPTED`    | Demande acceptée, technicien à affecter      |
| `IN_PROGRESS` | Intervention en cours                        |
| `COMPLETED`   | Intervention terminée                        |
| `REJECTED`    | Demande rejetée par AAM                      |
| `CANCELLED`   | Demande annulée                              |

### `FaultCode`

| Valeur                | Déclencheur                                       |
|-----------------------|---------------------------------------------------|
| `INVALID_REQUEST`     | Requête mal formée ou champ obligatoire manquant  |
| `UNKNOWN_EQUIPMENT`   | Barrière ou site inconnu du système AAM           |
| `DUPLICATE_REQUEST`   | Demande déjà en cours pour cet équipement         |
| `SERVICE_UNAVAILABLE` | Service AAM temporairement indisponible           |
| `TECHNICAL_ERROR`     | Erreur technique générique côté AAM               |

---

## 7. Binding SOAP

- Style : **document / literal**
- Transport : HTTP (`http://schemas.xmlsoap.org/soap/http`)
- Endpoint AAM (simulé) : `https://services.azur-access-maintenance.fr/maintenance/v1`

---

## 8. Périmètre P2.042 — exclusions

Les points suivants sont **hors périmètre** de P2.042 :

| Point                       | Tâche cible |
|-----------------------------|-------------|
| Authentification SOAP        | P2.043      |
| Timeouts et retry            | P2.043      |
| Circuit-breaker              | P2.043      |
| Implémentation client CXF   | P2.043      |
| Orchestration métier         | P2.044      |
| Journalisation des échanges  | P2.044      |

