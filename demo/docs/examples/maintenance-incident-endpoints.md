# Maintenance Incidents — Exemples d'endpoints (P2.054)

> Module : `azurcarpark-integration`
> Route de base : `/api/v1/maintenance-incidents`

---

## POST /api/v1/maintenance-incidents

Déclare un nouvel incident sur un équipement de parking et déclenche la transmission initiale au prestataire de maintenance.

### Rôles autorisés

`MANAGER`, `ADMIN`

### Corps de requête

```json
{
  "parkingSitePublicId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "parkingSiteCode": "SITE-NICE-CENTRAL",
  "equipmentCode": "BARRIER-ENTRANCE-01",
  "incidentType": "BARRIER_STUCK_OPEN",
  "severity": "HIGH",
  "description": "La barrière d'entrée reste bloquée en position ouverte depuis 09h15."
}
```

| Champ | Type | Obligatoire | Description |
|---|---|---|---|
| `parkingSitePublicId` | `string` (UUID) | ✅ | Identifiant public du site de parking (max 36 car.) |
| `parkingSiteCode` | `string` | ✅ | Code métier du site (max 50 car.) |
| `equipmentCode` | `string` | ✅ | Code de l'équipement en panne (max 100 car.) |
| `incidentType` | `enum` | ✅ | Type d'incident — voir valeurs ci-dessous |
| `severity` | `enum` | ✅ | Niveau de criticité — voir valeurs ci-dessous |
| `description` | `string` | ❌ | Description libre (max 500 car.) |

#### Valeurs `incidentType`

| Valeur | Description |
|---|---|
| `BARRIER_STUCK_OPEN` | Barrière bloquée en position ouverte |
| `BARRIER_STUCK_CLOSED` | Barrière bloquée en position fermée |
| `BARRIER_SLOW_RESPONSE` | Temps de réponse anormalement lent |
| `SENSOR_FAILURE` | Défaillance d'un capteur |
| `PAYMENT_TERMINAL_FAILURE` | Borne de paiement hors service |
| `OTHER` | Autre type d'incident |

#### Valeurs `severity`

| Valeur | Description |
|---|---|
| `LOW` | Impact minimal, pas d'urgence |
| `MEDIUM` | Gêne modérée |
| `HIGH` | Impact significatif sur l'exploitation |
| `CRITICAL` | Blocage complet, intervention immédiate requise |

### Réponse nominale — 201 Created

```http
HTTP/1.1 201 Created
Location: /api/v1/maintenance-incidents/7f000001-8f9e-1b0f-818f-9e1b0fd10000
Content-Type: application/json
```

```json
{
  "publicId": "7f000001-8f9e-1b0f-818f-9e1b0fd10000",
  "parkingSitePublicId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "parkingSiteCode": "SITE-NICE-CENTRAL",
  "equipmentCode": "BARRIER-ENTRANCE-01",
  "incidentType": "BARRIER_STUCK_OPEN",
  "severity": "HIGH",
  "incidentStatus": "DECLARED",
  "description": "La barrière d'entrée reste bloquée en position ouverte depuis 09h15.",
  "declaredBy": "manager",
  "declaredAt": "2026-04-11T09:20:00Z",
  "partnerCode": "AAM",
  "partnerSyncStatus": "SENT",
  "partnerRequestId": "AAM-2026-04-001",
  "lastPartnerSyncAt": "2026-04-11T09:20:01Z",
  "createdAt": "2026-04-11T09:20:00Z",
  "updatedAt": "2026-04-11T09:20:01Z",
  "createdBy": "manager",
  "updatedBy": "manager"
}
```

### Réponse — transmission SOAP échouée (incident conservé) — 201 Created

La déclaration locale est toujours persistée, même si la transmission partenaire échoue.
Le client peut identifier la situation via `partnerSyncStatus = FAILED`.

```json
{
  "publicId": "7f000001-8f9e-1b0f-818f-9e1b0fd10001",
  ...
  "partnerSyncStatus": "FAILED",
  "partnerRequestId": null,
  "lastPartnerSyncAt": "2026-04-11T09:20:01Z"
}
```

### Réponse — 400 Bad Request (validation)

```json
{
  "timestamp": "2026-04-11T09:20:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "La requête contient des champs invalides.",
  "path": "/api/v1/maintenance-incidents",
  "details": [
    {
      "field": "equipmentCode",
      "rejectedValue": "",
      "message": "Le code de l'équipement est obligatoire."
    }
  ]
}
```

### Réponse — 409 Conflict (doublon ouvert)

```json
{
  "timestamp": "2026-04-11T09:20:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "MAINTENANCE_INCIDENT_DUPLICATE_OPEN",
  "message": "Un incident ouvert existe déjà pour l'équipement « BARRIER-ENTRANCE-01 » sur le site « SITE-NICE-CENTRAL ».",
  "path": "/api/v1/maintenance-incidents",
  "details": []
}
```

---

## Règles métier

- Le champ `declaredBy` est résolu depuis le contexte de sécurité (utilisateur authentifié) — il n'est pas fourni par le client.
- Le `publicId` est un UUID v4 généré par le service — ne jamais le fournir dans la requête.
- `incidentStatus` vaut toujours `DECLARED` à la création.
- `partnerSyncStatus` vaut `SENT` en cas de transmission réussie, `FAILED` sinon.
- La suppression physique d'un incident n'est pas autorisée.
- Un incident avec `partnerSyncStatus = FAILED` reste dans le système pour un rejeu ultérieur (P2.045).
- La détection de doublon porte sur : même `parkingSiteCode` + même `equipmentCode` + statut ouvert (`DECLARED`, `ACKNOWLEDGED`, `IN_PROGRESS`).

