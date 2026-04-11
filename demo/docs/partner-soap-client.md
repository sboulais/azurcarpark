# Client SOAP runtime AAM — P2.043

Documentation technique du client SOAP d'AzurCarPark vers le partenaire
**AAM — Azur Access Maintenance**, implémenté en P2.043 dans le module
`azurcarpark-integration`.

---

## Architecture

```text
Domaine métier
     │  PartnerMaintenancePort (contrat interne stable)
     ▼
AamMaintenanceAdapter          — @Component — infrastructure.soap.aam.client/
     │  AamMaintenanceSoapRequestMapper  (P2.042)
     │  AamMaintenanceSoapResponseMapper (P2.042)
     │  SoapExchangeLogger              (P1.007)
     ▼
AamMaintenancePortType         — proxy CXF généré depuis le WSDL
     │
     ▼
AAM SOAP endpoint (HTTP/S + Basic Auth)
```

L'adaptateur est le **seul composant** qui connaît les classes CXF générées.
Le domaine métier ne voit que `PartnerMaintenancePort`, `MaintenanceRequestCommand`,
`MaintenanceRequestResult` et `MaintenanceRequestStatusResult`.

---

## Configuration

Toutes les propriétés sont externalisées sous le préfixe `integration.aam`.

| Propriété | Type | Défaut | Description |
|---|---|---|---|
| `integration.aam.endpoint-url` | String | — | URL de l'endpoint SOAP AAM **(obligatoire)** |
| `integration.aam.username` | String | — | Identifiant Basic Auth **(obligatoire)** |
| `integration.aam.password` | String | — | Mot de passe Basic Auth — **ne jamais logger** **(obligatoire)** |
| `integration.aam.connect-timeout-ms` | long | `5000` | Timeout TCP connexion (ms) |
| `integration.aam.receive-timeout-ms` | long | `15000` | Timeout réception réponse (ms) |
| `integration.aam.max-retries` | int | `2` | Nombre de retries après la 1re tentative |
| `integration.aam.retry-delay-ms` | long | `500` | Délai entre tentatives (ms) |

### Valeurs par profil

| Profil | `endpoint-url` | `username` | `password` | `max-retries` | `retry-delay-ms` |
|---|---|---|---|---|---|
| `dev` | `https://services.azur-access-maintenance.fr/maintenance/v1` | `azurcarpark-dev` | `${AAM_PASSWORD:secret-dev}` | 2 | 500 |
| `integration` | idem | `azurcarpark-int` | `${AAM_PASSWORD}` | 3 | 1000 |
| `prod` | idem | `azurcarpark-prod` | `${AAM_PASSWORD}` | 3 | 1000 |

> `AAM_PASSWORD` est une variable d'environnement Docker injectée par `docker-compose` en
> `integration` et `prod` (même pattern que `DB_PASSWORD`).

---

## Authentification sortante

**Mécanisme** : HTTP Basic Auth via l'`AuthorizationPolicy` du `HTTPConduit` CXF.

```java
// AamSoapClientConfig — extrait
final AuthorizationPolicy authPolicy = new AuthorizationPolicy();
authPolicy.setUserName(props.getUsername());
authPolicy.setPassword(props.getPassword());
authPolicy.setAuthorizationType("Basic");
conduit.setAuthorization(authPolicy);
```

Règles :
- Le mot de passe est lu depuis `AamSoapProperties` (externalisé, jamais codé en dur).
- Le header `Authorization` n'est **jamais** loggué (ni par CXF ni par `SoapExchangeLogger`).
- Pour un futur partenaire avec WS-Security ou OAuth, remplacer l'`AuthorizationPolicy`
  par les intercepteurs CXF appropriés dans la config dédiée.

---

## Timeouts

Deux timeouts sont configurés sur le `HTTPClientPolicy` du conduit CXF :

| Propriété CXF | Propriété Spring | Défaut |
|---|---|---|
| `connectionTimeout` | `integration.aam.connect-timeout-ms` | 5 000 ms |
| `receiveTimeout` | `integration.aam.receive-timeout-ms` | 15 000 ms |

Un `receiveTimeout` dépassé lève une `WebServiceException` (traitement identique
à une erreur réseau — voir ci-dessous).

---

## Politique de retry

Le retry est **automatique et borné** pour les erreurs transitoires.

### Codes de fault retryables

| Code | Comportement |
|---|---|
| `SERVICE_UNAVAILABLE` | Retry jusqu'à `max-retries` fois |
| `TECHNICAL_ERROR` | Retry jusqu'à `max-retries` fois |

### Codes de fault non retryables (propagation immédiate)

| Code | Comportement |
|---|---|
| `INVALID_REQUEST` | `PartnerMaintenanceFault` immédiate — 1 seule tentative |
| `UNKNOWN_EQUIPMENT` | `PartnerMaintenanceFault` immédiate — 1 seule tentative |
| `DUPLICATE_REQUEST` | `PartnerMaintenanceFault` immédiate — 1 seule tentative |

### Erreurs réseau / transport

`WebServiceException` (timeout, connexion refusée, etc.) → retry jusqu'à `max-retries` fois.
Si toutes les tentatives échouent → `TechnicalException(PARTNER_SOAP_ERROR)`.

### Nombre total d'appels

```
total_appels = 1 + max-retries
```

Exemple avec `max-retries=2` : 1 tentative initiale + 2 retries = **3 appels maximum**.

### Délai entre tentatives

Délai fixe : `retry-delay-ms` milliseconds (pas de backoff exponentiel en V1).
`Thread.sleep` — si le thread est interrompu, `TechnicalException(PARTNER_SOAP_ERROR)` est levée
et le flag d'interruption est restauré.

---

## Gestion des erreurs — résumé

| Situation | Exception propagée | Code |
|---|---|---|
| Fault fonctionnelle non retryable | `PartnerMaintenanceFault` | code WSDL (ex. `INVALID_REQUEST`) |
| Fault transitoire après épuisement | `PartnerMaintenanceFault` | `SERVICE_UNAVAILABLE` ou `TECHNICAL_ERROR` |
| Erreur réseau/timeout après épuisement | `TechnicalException` (unchecked) | `PARTNER_SOAP_ERROR` |
| Thread interrompu pendant le délai | `TechnicalException` (unchecked) | `PARTNER_SOAP_ERROR` |

Le domaine métier (P2.044) n'a qu'à gérer `PartnerMaintenanceFault` (checked) et
`TechnicalException` (unchecked, sous-type de `AzurCarParkException`).

---

## Journalisation SOAP

Chaque appel (toutes tentatives confondues) produit un log via `SoapExchangeLogger` :

```text
event=SOAP_CALL partner=AAM type=createMaintenanceRequest direction=OUT
  status=200 durationMs=42 correlationId=abc-123 result=SUCCESS

event=SOAP_CALL partner=AAM type=createMaintenanceRequest direction=OUT
  status=FAULT durationMs=350 correlationId=abc-123 result=FAILURE
  error="SERVICE_UNAVAILABLE: Service temporairement indisponible"
```

**Ne sont jamais loggués** : mot de passe, header `Authorization`, payload complet.

---

## Tests

| Classe de test | Couche | Nb tests |
|---|---|---|
| `AamSoapPropertiesTest` | config — POJO | 3 |
| `AamSoapClientConfigTest` | config — proxy CXF | 2 |
| `AamMaintenanceAdapterTest` | adaptateur — Mockito | 12 |

Toutes les classes de test utilisent l'instanciation directe (pas de `@SpringBootTest`).
Le délai de retry est fixé à `0 ms` dans les tests pour ne pas ralentir le build.

---

## Ajouter un futur partenaire

1. Créer `azurcarpark-integration/src/main/java/…/infrastructure/soap/<partenaire>/`
2. Ajouter `<partenaire>SoapProperties` + `<partenaire>SoapClientConfig` (même pattern que AAM)
3. Créer `<Partenaire>MaintenanceAdapter implements PartnerMaintenancePort`
4. Si les valeurs enum diffèrent du WSDL, implémenter une table de correspondance dans les mappers
5. Qualifier le bean `@Primary` ou via `@Qualifier` si les deux adaptatuers coexistent
6. Documenter dans `docs/partner-soap-mapping.md` §9 (procédure existante)

---

## Limites V1 (P2.043)

- **Pas de circuit-breaker** : aucun mécanisme n'empêche des appels répétés à un partenaire
  définitivement indisponible (prévu en P2.044+).
- **Délai de retry fixe** : pas de backoff exponentiel (suffisant pour la démonstration).
- **Pas de persistance du journal** : les logs SOAP sont écrits en sortie standard uniquement
  (la journalisation métier persistée est prévue en P2.044).
- **Basic Auth uniquement** : les mécanismes d'authentification avancés (WS-Security, OAuth2)
  ne sont pas implémentés.

