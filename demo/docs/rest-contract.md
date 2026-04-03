# Contrat REST — azurcarpark

## 1. Objet

Ce document définit les conventions communes du contrat REST de l’application **azurcarpark**.

Il sert de référence pour :
- la conception des endpoints ;
- l’implémentation backend ;
- les tests web ;
- la documentation manuelle de l’API.

Ce document remplace, pour l’instant, une spécification OpenAPI.

---

## 2. Principes généraux

Les principes retenus sont les suivants :

- API versionnée ;
- routes stables et lisibles ;
- ressources nommées au pluriel ;
- usage d’identifiants publics ;
- réponses JSON homogènes ;
- format d’erreur standardisé ;
- pagination, tri et filtrage cohérents ;
- vocabulaire stable entre code, tests et documentation.

---

## 3. Préfixe et versionnement

### Préfixe commun
Toutes les routes métier utilisent le préfixe :

```text
/api/v1
```

### Règle de versionnement
Le versionnement est porté par l’URL.

Exemples :

```text
/api/v1/parkings
/api/v1/subscriptions
/api/v1/reservations
```

### Règles
- une rupture majeure de contrat entraîne une nouvelle version ;
- les évolutions rétrocompatibles restent dans la même version ;
- tous les nouveaux endpoints doivent utiliser le préfixe `/api/v1`.

---

## 4. Convention de nommage des routes

### Règles
- noms de ressources en anglais ;
- ressources au pluriel ;
- pas de verbe dans l’URL si la méthode HTTP suffit ;
- identifiant public dans le chemin ;
- query parameters pour les filtres, le tri et la pagination.

### Exemples
```text
GET    /api/v1/parkings
GET    /api/v1/parkings/{publicId}
POST   /api/v1/parkings
```

### À éviter
```text
/api/v1/getParking
/api/v1/createParking
/api/v1/parking
```

---

## 5. Identifiants exposés

### Principe
L’API n’expose pas les identifiants techniques internes de base de données.

### Règle
- `id` reste interne à la persistance ;
- `publicId` est exposé dans l’API ;
- les routes utilisent `publicId`.

### Exemple
```text
GET /api/v1/parkings/{publicId}
```

### Réponse JSON
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

---

## 6. Conventions des réponses en succès

### 6.1 Lecture d’une ressource
Code HTTP :
- `200 OK`

Exemple :
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

### 6.2 Création d’une ressource
Code HTTP :
- `201 Created`

Recommandations :
- retourner la ressource créée ou un résumé cohérent ;
- fournir un header `Location` quand c’est pertinent.

Exemple :
```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

### 6.3 Réponse paginée
Structure recommandée :
```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalItems": 125,
  "totalPages": 7
}
```

---

## 7. Conventions des réponses d’erreur

Le projet réutilise le contrat d’erreur standard défini en P1.003.

### Structure type
```json
{
  "timestamp": "2026-03-29T10:15:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "PARKING_CODE_ALREADY_EXISTS",
  "message": "Un parking avec ce code existe déjà.",
  "path": "/api/v1/parkings",
  "details": []
}
```

### Mapping standard
- `400 Bad Request` : validation invalide
- `401 Unauthorized` : non authentifié
- `403 Forbidden` : accès refusé
- `404 Not Found` : ressource absente
- `409 Conflict` : conflit métier
- `500 Internal Server Error` : erreur technique

### Règles
- ne jamais exposer de stacktrace ;
- garder un message lisible côté client ;
- conserver les détails techniques dans les logs.

---

## 8. Pagination

### Paramètres standard
- `page`
- `size`
- `sort`

### Exemple
```text
GET /api/v1/parkings?page=0&size=20&sort=name,asc
```

### Règles
- index de page commençant à `0` ;
- `size` doit être borné ;
- une valeur par défaut doit être définie côté serveur ;
- la taille maximale doit être imposée côté serveur.

### Réponse paginée
```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalItems": 125,
  "totalPages": 7
}
```

---

## 9. Tri

### Paramètre standard
- `sort`

### Format
```text
sort=<champ>,<direction>
```

### Exemples
```text
sort=name,asc
sort=createdAt,desc
```

### Règles
- seuls les champs explicitement autorisés peuvent être triés ;
- la direction doit être `asc` ou `desc` ;
- toute demande invalide doit être rejetée proprement avec `400`.

---

## 10. Filtrage

### Principe
Le filtrage se fait via des query parameters explicites.

### Exemples
```text
GET /api/v1/parkings?active=true
GET /api/v1/parkings?code=NICE-AZUR-01
```

### Règles
- noms de filtres alignés avec le vocabulaire métier ;
- pas de DSL de recherche complexe ;
- valeurs invalides rejetées avec `400`.

---

## 11. Validation des requêtes

### Principe
Les DTO d’entrée doivent être validés avec `@Valid`.

### Conséquences
En cas de requête invalide :
- code HTTP `400`
- code d’erreur `VALIDATION_ERROR`
- détails par champ dans `details`

### Exemple
```json
{
  "code": "VALIDATION_ERROR",
  "message": "La requête est invalide.",
  "details": [
    {
      "field": "code",
      "message": "ne doit pas être vide"
    }
  ]
}
```

---

## 12. Conventions de sécurité

### Principe
Les endpoints métier sont protégés par défaut.

### Cas standard
- non authentifié → `401`
- authentifié mais non autorisé → `403`

### Règles
- ne pas exposer d’informations sensibles dans les réponses ;
- réutiliser le contrat d’erreur commun ;
- garder les détails techniques dans les logs sécurité.

---

## 13. En-têtes recommandés

### Content-Type
Toutes les requêtes et réponses JSON utilisent :

```text
Content-Type: application/json
```

### Accept
Le client peut utiliser :

```text
Accept: application/json
```

### Location
Pour les créations de ressource, `Location` est recommandé si pertinent.

---

## 14. Exemples de conventions pour `parking`

### Création
```text
POST /api/v1/parkings
```

### Consultation
```text
GET /api/v1/parkings/{publicId}
```

### Listing simple filtré
```text
GET /api/v1/parkings?active=true
```

---

## 14b. Endpoints `parking-sites` (P1.009)

### Règles d'autorisation

| Méthode | Chemin | Rôles autorisés |
|---------|--------|-----------------|
| `POST` | `/api/v1/parking-sites` | `MANAGER`, `ADMIN` |
| `GET` | `/api/v1/parking-sites/{publicId}` | `READONLY`, `MANAGER`, `ADMIN` |
| `POST` | `/api/v1/parking-sites/{publicId}/deactivate` | `MANAGER`, `ADMIN` |

> La désactivation est exposée via `POST /{publicId}/deactivate` (sémantique métier explicite).
> Aucun endpoint `DELETE` physique n'est exposé — la suppression physique est interdite.

### Création
```text
POST /api/v1/parking-sites
Content-Type: application/json

{
  "code": "SITE-NI-01",
  "name": "Site Nice Centre"
}
```

Réponse `201 Created` + header `Location: /api/v1/parking-sites/{publicId}` :
```json
{
  "publicId": "uuid-généré",
  "code": "SITE-NI-01",
  "name": "Site Nice Centre",
  "active": true,
  "createdAt": "2026-04-03T10:00:00Z",
  "updatedAt": "2026-04-03T10:00:00Z",
  "createdBy": "manager",
  "updatedBy": "manager"
}
```

### Consultation
```text
GET /api/v1/parking-sites/{publicId}
```

Réponse `200 OK` avec `ParkingSiteResponse`.

### Désactivation logique
```text
POST /api/v1/parking-sites/{publicId}/deactivate
```

Réponse `204 No Content`. Le site est passé en `active: false` ; aucune suppression physique n'est effectuée.

### Codes d'erreur spécifiques

| Code | HTTP | Déclencheur |
|------|------|-------------|
| `PARKING_SITE_CODE_ALREADY_EXISTS` | 409 | Code site déjà utilisé à la création |
| `PARKING_SITE_NOT_FOUND` | 404 | Site introuvable par `publicId` |

---

## 15. Règles de mise en œuvre

Tout nouvel endpoint REST doit :

- utiliser `/api/v1` ;
- exposer `publicId` et non `id` ;
- respecter le contrat d’erreur P1.003 ;
- appliquer les conventions de pagination / tri / filtrage si concerné ;
- être documenté dans les fichiers Markdown du projet.

---

## 16. Définition de terminé

Un endpoint REST est considéré comme conforme si :

- son URL suit la convention définie ;
- ses réponses de succès sont homogènes ;
- ses erreurs suivent le contrat standard ;
- son usage de `publicId` est correct ;
- sa documentation est à jour ;
- ses tests web couvrent le contrat minimal.
