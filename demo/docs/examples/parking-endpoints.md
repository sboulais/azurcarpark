# Exemples d’endpoints REST — ressource `parking`

## 1. Objet

Ce document illustre les conventions du contrat REST de **azurcarpark** sur la ressource `parking`.

Il sert d’exemple concret pour :
- la documentation manuelle ;
- l’implémentation backend ;
- les tests web ;
- l’alignement équipe sur les conventions REST.

---

## 2. Ressource concernée

Nom de ressource :
- `parking`

Collection REST :
- `/api/v1/parkings`

Identifiant exposé :
- `publicId`

Exemple :
- `PK-001`

---

## 3. Schéma fonctionnel minimal

### Champs exposés
- `publicId`
- `code`
- `name`
- `active`

### Exemple de représentation JSON
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

---

## 4. Créer un parking

### Endpoint
```text
POST /api/v1/parkings
```

### Authentification
Endpoint protégé.

### Requête
#### Headers
```text
Content-Type: application/json
Accept: application/json
```

#### Body
```json
{
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre"
}
```

### Règles métier minimales
- `code` obligatoire ;
- `name` obligatoire ;
- `code` unique ;
- `publicId` généré côté application ;
- `active = true` par défaut à la création.

### Réponse de succès
#### Code HTTP
```text
201 Created
```

#### Headers
Exemple :
```text
Location: /api/v1/parkings/PK-001
```

#### Body
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

### Erreurs possibles

#### Requête invalide
```text
400 Bad Request
```

Exemple :
```json
{
  "timestamp": "2026-03-29T10:15:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "La requête est invalide.",
  "path": "/api/v1/parkings",
  "details": [
    {
      "field": "code",
      "message": "ne doit pas être vide"
    }
  ]
}
```

#### Conflit métier
```text
409 Conflict
```

Exemple :
```json
{
  "timestamp": "2026-03-29T10:16:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "PARKING_CODE_ALREADY_EXISTS",
  "message": "Un parking avec ce code existe déjà.",
  "path": "/api/v1/parkings",
  "details": []
}
```

#### Non authentifié
```text
401 Unauthorized
```

#### Accès refusé
```text
403 Forbidden
```

---

## 5. Consulter un parking

### Endpoint
```text
GET /api/v1/parkings/{publicId}
```

### Exemple
```text
GET /api/v1/parkings/PK-001
```

### Réponse de succès
#### Code HTTP
```text
200 OK
```

#### Body
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

### Erreurs possibles

#### Ressource absente
```text
404 Not Found
```

Exemple :
```json
{
  "timestamp": "2026-03-29T10:17:00Z",
  "status": 404,
  "error": "Not Found",
  "code": "PARKING_NOT_FOUND",
  "message": "Parking introuvable.",
  "path": "/api/v1/parkings/PK-001",
  "details": []
}
```

#### Non authentifié
```text
401 Unauthorized
```

#### Accès refusé
```text
403 Forbidden
```

---

## 6. Lister les parkings actifs

## Endpoint
```text
GET /api/v1/parkings?active=true
```

### Variante paginée recommandée
```text
GET /api/v1/parkings?active=true&page=0&size=20&sort=name,asc
```

### Paramètres
- `active` : filtre booléen
- `page` : index de page à partir de `0`
- `size` : taille demandée
- `sort` : tri au format `champ,direction`

### Réponse de succès
```json
{
  "items": [
    {
      "publicId": "PK-001",
      "code": "NICE-AZUR-01",
      "name": "Parking Azur Centre",
      "active": true
    },
    {
      "publicId": "PK-002",
      "code": "NICE-AZUR-02",
      "name": "Parking Azur Gare",
      "active": true
    }
  ],
  "page": 0,
  "size": 20,
  "totalItems": 2,
  "totalPages": 1
}
```

### Erreurs possibles

#### Paramètre invalide
```text
400 Bad Request
```

#### Non authentifié
```text
401 Unauthorized
```

#### Accès refusé
```text
403 Forbidden
```

---

## 7. Conventions de tests associées

Les tests web de la ressource `parking` doivent au minimum vérifier :

### POST
- `201 Created` si création réussie ;
- `400` si `code` ou `name` absent ;
- `409` si doublon de code ;
- `401` si non authentifié ;
- `403` si rôle insuffisant.

### GET par identifiant
- `200 OK` si la ressource existe ;
- `404` si absente ;
- `401` si non authentifié ;
- `403` si rôle insuffisant.

### GET filtré / paginé
- structure JSON attendue ;
- pagination correcte ;
- tri correct si activé ;
- rejet propre des paramètres invalides.

---

## 8. Résumé des conventions appliquées

La ressource `parking` illustre les règles suivantes :

- URL versionnées en `/api/v1`
- ressource au pluriel : `parkings`
- usage de `publicId`
- réponses JSON homogènes
- contrat d’erreur P1.003
- filtres via query parameters
- pagination standardisée
- tri standardisé
- endpoint protégé par le socle sécurité

---

## 9. Référence

Ce document doit être lu avec :

- `docs/rest-contract.md`

Il constitue un exemple concret d’application du contrat REST du projet.
