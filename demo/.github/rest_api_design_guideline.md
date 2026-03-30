# Résumé opérationnel — *REST API Design Rulebook* (Mark Massé)

## Objectif du document

Ce résumé condense les idées du livre en un guide exploitable par un **agent de codage** chargé de concevoir ou d’implémenter une API REST cohérente.

Il se concentre sur :

- les **principes structurants** de conception REST ;
- les **bonnes pratiques concrètes** de modélisation, d’URI, de méthodes HTTP, de codes de statut, de représentations et d’erreurs ;
- des **exemples directement réutilisables** ;
- une **checklist de génération de code**.

> Note de contexte : le livre date de 2012. Les principes fondamentaux REST, HTTP, modélisation des ressources, statelessness, caching, sémantique des codes HTTP et cohérence des représentations restent très utiles. En revanche, certaines recommandations relèvent davantage du contexte historique de l’époque, notamment **JSONP**, certains aspects de **WRML**, ou l’idée qu’une API devrait idéalement être conçue via un outil graphique.

---

## 1. Idée centrale du livre

La thèse principale est simple :

**une API REST de qualité doit être conçue comme un système uniforme de ressources, et non comme un simple habillage HTTP posé sur des fonctions métier.**

Autrement dit :

- on **modélise d’abord les ressources** ;
- on **exprime les interactions via HTTP**, sans détourner ses conventions ;
- on **rend les messages auto-descriptifs** ;
- on cherche la **cohérence globale** pour simplifier la vie des clients, des serveurs, des middlewares et des équipes.

Le livre s’appuie sur les contraintes REST classiques :

- client–server ;
- uniform interface ;
- layered system ;
- cache ;
- stateless ;
- code-on-demand (optionnel).

Pour un agent de codage, cela implique :

1. raisonner en **ressources** plutôt qu’en opérations RPC ;
2. utiliser **HTTP selon sa sémantique native** ;
3. produire des **représentations stables, lisibles et cohérentes** ;
4. faire de la **consistance un objectif de conception**, pas une conséquence accidentelle.

---

## 2. Principe directeur pour un agent de codage

### Règle mentale à appliquer avant d’écrire le moindre endpoint

Pour chaque besoin métier, l’agent doit se poser les questions suivantes :

1. **Quelle est la ressource métier ?**
2. **Quel est son type ?** document, collection, store, ou controller.
3. **Quelle URI l’identifie proprement ?**
4. **Quelle méthode HTTP exprime l’action ?**
5. **Quel code de statut décrit le résultat ?**
6. **Quelle représentation retourner ?**
7. **Quels headers rendent l’échange robuste ?**
8. **Quelles erreurs doivent être normalisées ?**
9. **Quelles informations doivent être navigables via liens ?**
10. **Comment conserver la compatibilité côté client ?**

Si ces points ne sont pas explicités, l’API n’est pas vraiment conçue.

---

## 3. Modélisation des ressources

Le livre propose 4 archétypes de ressources. C’est probablement l’une de ses idées les plus directement utiles pour un agent de codage.

### 3.1 Document

Représente une entité singulière, proche d’un enregistrement ou d’une instance.

Exemples :

- `/users/1234`
- `/orders/2025-000184`
- `/projects/alpha`

Usage :

- lecture d’un objet métier précis ;
- mise à jour de son état ;
- inclusion de champs et de liens vers des ressources liées.

### 3.2 Collection

Répertoire géré par le serveur contenant des ressources homogènes.

Exemples :

- `/users`
- `/orders`
- `/projects/alpha/tasks`

Usage :

- lister des ressources ;
- créer une nouvelle ressource via `POST`.

### 3.3 Store

Répertoire géré par le client, où le client choisit l’identifiant de l’élément stocké.

Exemple :

- `PUT /users/1234/favorites/alonso`

Usage :

- cas où le client décide de la clé de la ressource.

### 3.4 Controller

Ressource procédurale pour une action qui ne se mappe pas naturellement sur CRUD.

Exemples :

- `POST /alerts/245743/resend`
- `POST /orders/2025-000184/cancel`
- `POST /reports/monthly/generate`

Usage :

- opérations métier explicites ;
- traitements non purement CRUD.

### Consigne forte pour l’agent

**Une ressource ne doit pas être hybride.**

Ne pas mélanger dans un même endpoint :

- un comportement de collection ;
- une commande procédurale ;
- une ressource document.

Quand un besoin semble ambigu, l’agent doit **séparer les concepts** plutôt que produire un endpoint “fourre-tout”.

---

## 4. Conception des URI

Le livre insiste sur le fait qu’une API REST se lit d’abord à travers ses URI.

### Bonnes pratiques clés

- utiliser `/` pour refléter une hiérarchie ;
- éviter le slash terminal ;
- préférer les **hyphens** aux underscores ;
- préférer les **minuscules** ;
- ne pas mettre d’extension de fichier dans l’URI (`.json`, `.xml`) ;
- réserver les noms de segments à la **structure métier**, pas au format ;
- utiliser des **noms singuliers** pour les documents ;
- utiliser des **noms pluriels** pour les collections et stores ;
- utiliser des **verbes** uniquement pour les controllers.

### Exemples corrects

```text
GET /users
GET /users/1234
POST /users
PUT /users/1234
DELETE /users/1234
POST /users/1234/reset-password
```

### Anti-patterns

```text
GET /getUsers
POST /createUser
GET /deleteUser/1234
POST /users/delete/1234
GET /users.json
```

### Règle importante

**Les noms CRUD ne doivent pas apparaître dans les URI.**

Le verbe est porté par la **méthode HTTP**, pas par le chemin, sauf dans le cas d’un controller métier réel.

### Query parameters

Le livre recommande d’utiliser la query string pour :

- filtrer une collection ;
- paginer ;
- demander des réponses partielles ;
- demander l’embarquement de ressources liées.

Exemples :

```text
GET /users?role=admin
GET /users?pageSize=25&pageStartIndex=50
GET /students/morgan?fields=(firstName,birthDate)
GET /students/morgan?embed=(favoriteClass)
```

### Consigne pour un agent de codage

Quand il génère une API, l’agent doit :

- **partir du domaine métier** ;
- construire des chemins stables et lisibles ;
- éviter les URI orientées framework, base de données ou cas d’usage ponctuels.

---

## 5. Utiliser HTTP selon sa vraie sémantique

Le livre est très clair : **ne pas détourner HTTP**.

### Mapping recommandé

#### GET

À utiliser pour récupérer une représentation de ressource.

- sans effet de bord ;
- répétable ;
- idéalement cacheable.

Exemple :

```http
GET /greeting
```

#### HEAD

À utiliser pour récupérer uniquement les headers.

Utile pour :

- vérifier l’existence ;
- lire les métadonnées ;
- inspecter `ETag`, `Last-Modified`, `Content-Type`.

#### PUT

À utiliser pour :

- créer une ressource dans un store quand l’URI est connue du client ;
- mettre à jour une ressource mutable.

Exemples :

```http
PUT /users/1234/preferences/theme
PUT /accounts/abc/buckets/objects/4321
```

#### POST

À utiliser pour :

- créer une ressource dans une collection ;
- exécuter un controller.

Exemples :

```http
POST /users
POST /orders/2025-000184/cancel
```

#### DELETE

À utiliser pour supprimer une ressource de son parent.

Exemple :

```http
DELETE /users/1234
```

#### OPTIONS

À utiliser pour exposer les interactions disponibles sur une ressource.

### Anti-pattern majeur

**Ne jamais utiliser GET ou POST pour “tunneler” une autre méthode.**

Exemples à proscrire :

```text
GET /deleteUser?id=1234
POST /users/1234?action=delete
POST /users/1234?_method=DELETE
```

### Consigne pour un agent de codage

Si l’agent détecte qu’une opération est exprimée par un endpoint de type RPC, il doit tenter la transformation suivante :

- identifier s’il s’agit en réalité d’une lecture, création, mise à jour, suppression ou action métier ;
- remapper vers **GET / POST / PUT / DELETE** ;
- n’utiliser un controller que si l’opération n’est pas naturellement CRUD.

---

## 6. Codes de statut HTTP à appliquer proprement

Le livre donne une discipline forte sur les statuts.

### Réussites

- `200 OK` : succès générique ;
- `201 Created` : création réussie ;
- `202 Accepted` : traitement asynchrone démarré ;
- `204 No Content` : succès sans corps de réponse.

### Redirections et cache

- `301 Moved Permanently` : ressource déplacée de manière durable ;
- `303 See Other` : redirection vers une autre URI ;
- `304 Not Modified` : optimisation conditionnelle/caching ;
- `307 Temporary Redirect` : redirection temporaire en conservant la méthode.

### Erreurs client et serveur

- `400 Bad Request` : erreur de requête générique ;
- `401 Unauthorized` : problème de credentials ;
- `403 Forbidden` : accès interdit malgré une requête comprise ;
- `404 Not Found` : ressource introuvable ;
- `405 Method Not Allowed` : méthode non supportée ;
- `406 Not Acceptable` : représentation demandée non servable ;
- `409 Conflict` : conflit d’état ;
- `412 Precondition Failed` : précondition non satisfaite ;
- `415 Unsupported Media Type` : format d’entrée non supporté ;
- `500 Internal Server Error` : défaillance côté API.

### Règle critique

**Ne jamais renvoyer `200 OK` pour signaler une erreur dans le body.**

Exemple à proscrire :

```json
{
  "success": false,
  "error": "User not found"
}
```

avec statut `200`.

Le bon comportement est :

- `404` si l’utilisateur n’existe pas ;
- `409` si l’état est incompatible ;
- `400` si la requête est invalide.

### Bon réflexe pour un agent de codage

L’agent doit choisir le statut selon la **nature du résultat**, pas selon la facilité d’implémentation.

---

## 7. Métadonnées HTTP indispensables

Le livre rappelle qu’une API REST sérieuse ne vit pas seulement dans le body JSON.

### Headers à gérer

#### `Content-Type`

Obligatoire pour décrire le format de la représentation.

#### `Content-Length`

Recommandé pour expliciter la taille du contenu.

#### `Last-Modified`

Recommandé pour indiquer la date de dernière modification.

#### `ETag`

Très important pour gérer la version d’état d’une représentation.

#### `Location`

Obligatoire après une création réussie pour indiquer l’URI de la nouvelle ressource.

Exemple :

```http
HTTP/1.1 201 Created
Location: /users/1234
```

#### `Cache-Control`, `Expires`, `Date`

À utiliser pour encourager le caching quand c’est pertinent.

### Point majeur

**Encourager le caching est un objectif de conception**, pas un détail optionnel.

### PUT conditionnel

Le livre recommande les mises à jour conditionnelles sur les stores via ETag et préconditions.

Exemple conceptuel :

1. le client lit une ressource et reçoit un `ETag` ;
2. il renvoie un `PUT` avec `If-Match` ;
3. si la ressource a changé entre-temps, l’API répond `412 Precondition Failed`.

### Consigne pour l’agent

Tout endpoint de lecture ou de mise à jour doit être évalué sous l’angle :

- cacheabilité ;
- concurrence optimiste ;
- auto-description via headers.

---

## 8. Représentations : structure, liens, schémas, erreurs

### 8.1 JSON comme format principal

Le livre recommande clairement de supporter JSON pour les représentations.

Bonnes pratiques :

- JSON bien formé ;
- structure simple ;
- pas d’enveloppe artificielle inutile.

### Anti-pattern

Éviter d’ajouter une enveloppe globale systématique sans besoin réel.

À éviter :

```json
{
  "status": "success",
  "data": {
    "id": 1234,
    "name": "Alice"
  }
}
```

si l’enveloppe n’apporte aucune sémantique uniforme exploitable.

Préférer :

```json
{
  "id": 1234,
  "name": "Alice",
  "links": {
    "self": {
      "href": "/users/1234",
      "rel": "self"
    }
  }
}
```

### 8.2 Hypermedia

Le livre pousse une approche cohérente pour représenter les liens.

Idées clés :

- représenter les liens de manière uniforme ;
- représenter aussi les **relations de liens** de manière uniforme ;
- inclure un lien `self` ;
- limiter les points d’entrée ;
- exposer les actions disponibles selon l’état courant de la ressource.

### Exemple de structure de lien

```json
{
  "links": {
    "self": {
      "href": "/students/morgan",
      "rel": "self"
    },
    "favoriteClass": {
      "href": "/classes/japn-301",
      "rel": "favoriteClass"
    }
  }
}
```

### Interprétation utile pour un agent moderne

Même si l’approche WRML n’est pas devenue standard, l’idée reste excellente :

- **les liens doivent être uniformes** ;
- **les actions disponibles doivent être découvrables** ;
- **l’état de la ressource doit influencer les liens exposés**.

Exemple :

- si une commande `cancel` n’est autorisée que pour une commande en statut `PENDING`, alors le lien ou l’action `cancel` ne devrait être exposé que dans cet état.

### 8.3 Réponses partielles

Le livre propose de permettre au client de demander seulement certains champs.

Exemple :

```http
GET /students/morgan?fields=(firstName,birthDate)
```

Réponse :

```json
{
  "firstName": "Morgan",
  "birthDate": "1992-07-31"
}
```

C’est utile pour :

- réduire la bande passante ;
- accélérer certaines vues ;
- éviter de surcharger les clients.

### 8.4 Embarquer des ressources liées

Le livre propose aussi un mécanisme d’embed.

Exemple :

```http
GET /students/morgan?embed=(favoriteClass)
```

Réponse conceptuelle :

```json
{
  "firstName": "Morgan",
  "birthDate": "1992-07-31",
  "favoriteClass": {
    "id": "japn-301",
    "name": "Third-Year Japanese"
  },
  "links": {
    "self": {
      "href": "/students/morgan",
      "rel": "self"
    }
  }
}
```

### 8.5 Représentation des erreurs

Le livre recommande une forme cohérente et explicite.

Forme simple d’erreur :

```json
{
  "id": "Update Failed",
  "description": "Failed to update /users/1234"
}
```

Forme conteneur pour plusieurs erreurs :

```json
{
  "elements": [
    {
      "id": "Update Failed",
      "description": "Failed to update /users/1234"
    }
  ]
}
```

### Ce qu’un agent de codage doit en déduire

Même si la forme exacte peut être adaptée, il faut au minimum :

- un **code d’erreur stable** ;
- un **message lisible** ;
- un **mapping explicite avec le statut HTTP** ;
- une structure uniforme dans toute l’API.

Exemple moderne recommandé :

```json
{
  "errors": [
    {
      "code": "USER_UPDATE_CONFLICT",
      "message": "L'utilisateur ne peut pas être mis à jour dans son état actuel.",
      "resource": "/users/1234"
    }
  ]
}
```

---

## 9. Versioning et compatibilité

Le livre défend une idée importante :

**un changement de représentation n’implique pas forcément une nouvelle URI.**

### Recommandations

- ne pas versionner les concepts métier dans l’URI par réflexe ;
- utiliser des **schémas** pour faire évoluer la forme des représentations ;
- utiliser les **ETags** pour versionner l’état concret d’une ressource.

### Interprétation pratique pour aujourd’hui

Pour un agent de codage, cela donne :

- éviter `v1`, `v2` dans les URI tant qu’il ne s’agit pas d’un vrai changement de concept ;
- préférer les évolutions backward-compatible ;
- ajouter des champs plutôt qu’en casser ;
- traiter les ruptures comme des décisions d’architecture, pas comme un automatisme.

---

## 10. Sécurité et préoccupations client

Le livre mentionne :

- OAuth pour protéger les ressources ;
- l’usage de solutions d’API management ;
- le support de clients multiples ;
- des mécanismes de composition de réponse adaptés au besoin réel.

### Point utile pour un agent de codage

La sécurité ne doit pas déformer le modèle REST.

Autrement dit :

- l’authentification et l’autorisation doivent être gérées **autour** des ressources ;
- elles ne justifient pas de casser les sémantiques HTTP ;
- `401` et `403` doivent être distingués proprement.

### JSONP et CORS

Le livre recommande JSONP et CORS pour les clients JavaScript de l’époque.

Interprétation moderne :

- **CORS reste pertinent** ;
- **JSONP est aujourd’hui obsolète** dans la plupart des architectures modernes.

---

## 11. Les meilleurs enseignements pour un agent de codage

Voici la synthèse la plus exploitable sous forme de règles de génération.

### 11.1 Règles de conception

1. Modéliser le domaine en **ressources** avant de coder.
2. Affecter à chaque ressource **un seul archétype**.
3. Concevoir des URI **stables, lisibles, hiérarchiques**.
4. Utiliser HTTP **sans tunneling**.
5. Choisir les codes de statut avec précision.
6. Standardiser les headers importants.
7. Uniformiser la structure des réponses et des erreurs.
8. Ajouter des liens cohérents entre ressources.
9. Préserver la compatibilité côté client.
10. Favoriser la cohérence à l’échelle de toute l’API.

### 11.2 Règles de naming

- document : singulier ;
- collection : pluriel ;
- store : pluriel ;
- controller : verbe ou locution verbale ;
- segments : minuscules ;
- séparateurs : `-` ;
- pas d’underscore ;
- pas d’extensions de format dans les URI.

### 11.3 Règles de comportement

- `GET` lit ;
- `HEAD` lit les headers ;
- `POST` crée dans une collection ou exécute un controller ;
- `PUT` remplace/met à jour ;
- `DELETE` supprime ;
- `OPTIONS` décrit les interactions possibles.

### 11.4 Règles d’erreur

- jamais `200` pour une erreur ;
- toujours mapper les erreurs à un vrai statut HTTP ;
- garder une structure d’erreur uniforme ;
- fournir un code d’erreur stable exploitable par le client.

---

## 12. Checklist prête à l’emploi pour générer une API REST

L’agent peut suivre cette checklist pour chaque endpoint.

### A. Modélisation

- [ ] La ressource métier est clairement identifiée.
- [ ] Son archétype est connu : document / collection / store / controller.
- [ ] L’URI reflète le modèle métier et non une opération technique.

### B. URI

- [ ] Le chemin est en minuscules.
- [ ] Les mots composés utilisent `-`.
- [ ] Pas d’extension `.json` ou `.xml`.
- [ ] Pas de verbe CRUD dans le chemin.
- [ ] Le slash terminal est évité.

### C. Méthode HTTP

- [ ] `GET` uniquement pour lecture.
- [ ] `POST` uniquement pour création en collection ou action métier.
- [ ] `PUT` pour mise à jour/remplacement.
- [ ] `DELETE` pour suppression.
- [ ] Pas de tunneling.

### D. Statuts

- [ ] `200`, `201`, `202`, `204` selon le cas réel.
- [ ] `400`, `401`, `403`, `404`, `409`, `412`, `415`, `500` gérés explicitement.
- [ ] `405` inclut le header `Allow`.

### E. Headers

- [ ] `Content-Type` est renseigné.
- [ ] `Location` est renvoyé après création.
- [ ] `ETag` / `Last-Modified` sont prévus si pertinents.
- [ ] Le caching est pensé, pas subi.

### F. Représentation

- [ ] JSON clair et cohérent.
- [ ] `self` présent si utile.
- [ ] Liens vers les ressources liées ou actions disponibles.
- [ ] Format d’erreur uniforme.
- [ ] Support éventuel de `fields` et `embed` si nécessaire.

### G. Compatibilité

- [ ] Les changements de représentation sont backward-compatible si possible.
- [ ] Les URI ne changent pas sans changement réel de concept.
- [ ] Les clients peuvent continuer à fonctionner avec des ajouts non destructifs.

---

## 13. Exemples synthétiques prêts à coder

### Exemple 1 — Collection + document

```http
POST /users
Content-Type: application/json

{
  "email": "alice@example.com",
  "displayName": "Alice"
}
```

Réponse :

```http
HTTP/1.1 201 Created
Location: /users/1234
Content-Type: application/json
```

```json
{
  "id": "1234",
  "email": "alice@example.com",
  "displayName": "Alice",
  "links": {
    "self": {
      "href": "/users/1234",
      "rel": "self"
    }
  }
}
```

### Exemple 2 — Mise à jour conditionnelle

```http
PUT /users/1234
If-Match: "user-1234-v5"
Content-Type: application/json

{
  "displayName": "Alice Martin"
}
```

Si la version a changé :

```http
HTTP/1.1 412 Precondition Failed
Content-Type: application/json
```

```json
{
  "errors": [
    {
      "code": "PRECONDITION_FAILED",
      "message": "La ressource a été modifiée par un autre processus."
    }
  ]
}
```

### Exemple 3 — Controller métier

```http
POST /orders/2025-000184/cancel
Content-Type: application/json

{
  "reason": "customer_request"
}
```

Réponse possible :

```http
HTTP/1.1 200 OK
Content-Type: application/json
```

```json
{
  "id": "2025-000184",
  "status": "CANCELLED",
  "links": {
    "self": {
      "href": "/orders/2025-000184",
      "rel": "self"
    }
  }
}
```

### Exemple 4 — Réponse partielle

```http
GET /users/1234?fields=(id,displayName)
```

```json
{
  "id": "1234",
  "displayName": "Alice Martin"
}
```

### Exemple 5 — Erreur métier cohérente

```http
DELETE /stores/main/items
```

```http
HTTP/1.1 409 Conflict
Content-Type: application/json
```

```json
{
  "errors": [
    {
      "code": "STORE_NOT_EMPTY",
      "message": "Impossible de supprimer le store car il contient encore des éléments."
    }
  ]
}
```

---

## 14. Anti-patterns à interdire dans les consignes d’un agent de codage

### Anti-patterns d’URI

- `/getUsers`
- `/create-order`
- `/deleteUser/1234`
- `/users.json`
- `/Users/GetAll`

### Anti-patterns HTTP

- utiliser `POST` pour tout ;
- utiliser `GET` pour des actions destructrices ;
- renvoyer `200` avec une erreur métier ;
- ignorer `Location` après création ;
- ignorer les headers de cache et de concurrence.

### Anti-patterns de représentation

- réponses différentes selon les équipes sans convention commune ;
- champs d’erreur incohérents selon les endpoints ;
- liens absents alors qu’ils sont essentiels à la navigation ;
- enveloppes inutiles partout ;
- confusion entre structure métier et structure de transport.

### Anti-patterns d’évolution

- versionner chaque endpoint dans l’URI par réflexe ;
- casser les clients pour de simples changements de forme ;
- exposer les détails du backend dans les URI ou payloads.

---

## 15. Prompt recommandé pour un agent de codage

```text
Conçois l’API suivante comme une API REST orientée ressources.

Contraintes :
- modéliser explicitement les ressources et leur archétype (document, collection, store, controller) ;
- générer des URI lisibles, stables, hiérarchiques, en minuscules, sans verbes CRUD ni extension de format ;
- choisir les méthodes HTTP selon leur sémantique réelle ;
- renvoyer des codes HTTP précis ;
- utiliser Content-Type, Location, ETag et Last-Modified quand c’est pertinent ;
- standardiser les réponses JSON et les erreurs ;
- inclure un lien self et des liens d’action quand cela aide le client ;
- prévoir si utile fields, pagination et embed ;
- éviter tout style RPC déguisé.

Livrables attendus :
1. ressource model ;
2. table des endpoints ;
3. exemples request/response ;
4. format d’erreur ;
5. règles de compatibilité/versioning.
```

---

## 16. Conclusion

Le livre défend une vision exigeante mais féconde :

- une API REST n’est pas une simple liste d’URLs ;
- c’est un **modèle uniforme de ressources** ;
- HTTP ne doit pas être contourné ;
- la cohérence est un multiplicateur de qualité ;
- une bonne conception REST facilite autant le **développement serveur** que l’**intégration client**.

Pour un agent de codage, la meilleure traduction de ce livre est la suivante :

> **modélise d’abord, nomme proprement, respecte HTTP, standardise les réponses, rends l’API prévisible.**

---

## 17. Résumé ultra-court pour Copilot / agent de génération

```text
Conçois l’API en termes de ressources, pas de fonctions.
Utilise 4 archétypes : document, collection, store, controller.
URI : hiérarchiques, lisibles, minuscules, hyphens, sans .json, sans verbes CRUD.
GET lit, POST crée/exécute, PUT met à jour/remplace, DELETE supprime, HEAD lit les headers.
Utilise des statuts HTTP précis : 200/201/202/204/400/401/403/404/405/406/409/412/415/500.
Ne jamais renvoyer 200 pour une erreur.
Standardise les payloads JSON, les erreurs, les liens, les headers.
Ajoute Location après création, ETag/Last-Modified si utile, et pense cache.
Préserve la compatibilité et évite de versionner l’URI sans vrai changement de concept.
```
