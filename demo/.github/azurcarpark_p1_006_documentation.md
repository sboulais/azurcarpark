# Roadmap P1.006 — Conventions de contrat REST (sans OpenAPI)

## Référence backlog

- **Tâche** : P1.006
- **User story associée** : US-20
- **Libellé backlog d’origine** : Configurer OpenAPI et les conventions de contrat REST

## Adaptation retenue

Dans cette version, le périmètre est traité **sans OpenAPI**.

La tâche P1.006 est donc reformulée ainsi :

> **Définir, implémenter et documenter les conventions communes du contrat REST de l’application azurcarpark, sans génération OpenAPI.**

---

## Objectif

Mettre en place un cadre commun pour les endpoints REST afin de garantir :

- une API cohérente ;
- des conventions de requête et de réponse stables ;
- des règles homogènes de pagination, tri et filtrage ;
- un usage clair des identifiants publics ;
- un versionnement explicite ;
- une documentation technique légère, mais suffisante sans OpenAPI.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- architecture Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- API REST ;
- gestion standardisée des erreurs en **P1.003** ;
- socle sécurité en **P1.004**.

Dans ce contexte, l’absence d’OpenAPI impose de formaliser manuellement un contrat REST commun pour éviter les dérives entre endpoints.

---

## Travail attendu du backlog (adapté)

Le backlog d’origine demandait :

- activer la génération OpenAPI ;
- définir les conventions de pagination, tri, filtrage, identifiants publics et versionnement ;
- documenter les schémas de requête et de réponse de base.

Dans cette adaptation **sans OpenAPI**, on conserve :

- la définition des conventions REST ;
- la documentation des schémas de requête/réponse ;
- un exemple d’endpoint documenté de bout en bout ;

et on remplace OpenAPI par :

- une **documentation Markdown manuelle**
- et une **implémentation concrète dans les premiers endpoints REST**

---

## Périmètre fonctionnel

### Inclus
- versionnement de l’API ;
- structure standard des URLs ;
- usage des identifiants publics ;
- conventions de pagination ;
- conventions de tri ;
- conventions de filtrage ;
- conventions des réponses de succès ;
- conventions des réponses d’erreur ;
- documentation manuelle d’au moins un endpoint.

### Exclu à ce stade
- génération automatique de spec OpenAPI ;
- Swagger UI ;
- catalogage exhaustif de tous les endpoints ;
- HATEOAS ;
- versionnement complexe multi-contrats.

---

## Décision d’architecture recommandée

Le contrat REST doit être fondé sur des conventions simples, stables et réutilisables :

- versionnement par URL ;
- endpoints en anglais ;
- identifiants publics exposés ;
- réponses JSON homogènes ;
- pagination simple et explicite ;
- tri et filtrage basés sur des query parameters ;
- format d’erreur aligné sur P1.003 ;
- documentation en Markdown maintenue dans le dépôt.

---

## Roadmap détaillée

### 1. Définir la convention globale d’URL

Fixer la structure des routes REST.

Convention recommandée :

- préfixe commun : `/api/v1`
- ressources au pluriel
- noms de ressources en anglais
- pas de verbe dans l’URL quand l’opération HTTP suffit à exprimer l’intention

Exemples :

- `GET /api/v1/parkings`
- `GET /api/v1/parkings/{publicId}`
- `POST /api/v1/parkings`

**Livrable** : convention d’URL documentée.

---

### 2. Définir la règle de versionnement

Le versionnement recommandé est :

- version dans l’URL : `/api/v1/...`

Règles associées :

- une rupture de contrat majeure implique un changement de version ;
- les évolutions rétrocompatibles restent dans la même version ;
- les premiers endpoints du projet utilisent tous la même version.

**Livrable** : convention de versionnement documentée.

---

### 3. Définir l’usage des identifiants publics

Le projet doit exposer des identifiants publics stables, et non les identifiants techniques internes.

Convention recommandée :

- exposer `publicId` dans l’API ;
- conserver `id` uniquement côté persistance ;
- les chemins REST utilisent `publicId` ;
- les réponses JSON exposent `publicId` comme identifiant externe principal.

Exemple :

- `GET /api/v1/parkings/{publicId}`

**Livrable** : règle commune sur les identifiants publics.

---

### 4. Définir les conventions de réponse en succès

Fixer une structure minimale cohérente des réponses JSON.

Pour une ressource simple :

```json
{
  "publicId": "PK-001",
  "code": "NICE-AZUR-01",
  "name": "Parking Azur Centre",
  "active": true
}
```

Pour une création :

- `201 Created`
- header `Location` si pertinent
- corps de réponse contenant la ressource créée ou un résumé cohérent

Pour une suppression logique future :
- éviter les corps inutiles si non nécessaires

**Livrable** : convention de réponse de succès.

---

### 5. Définir les conventions de pagination

Même si tous les endpoints ne paginent pas encore, la convention doit être posée.

Convention recommandée :

#### Paramètres de requête
- `page`
- `size`
- `sort`

Exemple :

```text
GET /api/v1/parkings?page=0&size=20&sort=name,asc
```

#### Réponse paginée recommandée
```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalItems": 125,
  "totalPages": 7
}
```

Décisions à figer :

- index de page commençant à `0`
- taille par défaut
- taille maximale autorisée

**Livrable** : convention de pagination documentée.

---

### 6. Définir les conventions de tri

Le tri doit être cohérent avec la pagination.

Convention recommandée :

- paramètre `sort`
- format : `champ,direction`
- plusieurs tris possibles si besoin plus tard

Exemples :

- `sort=name,asc`
- `sort=createdAt,desc`

Règles à poser :

- champs triables explicitement autorisés ;
- direction par défaut si absente ;
- rejet propre si champ non supporté.

**Livrable** : convention de tri documentée.

---

### 7. Définir les conventions de filtrage

Le filtrage doit rester simple et lisible.

Convention recommandée :

- query parameters explicites

Exemples :

- `GET /api/v1/parkings?active=true`
- `GET /api/v1/parkings?code=NICE-AZUR-01`

Règles à fixer :

- noms de filtres alignés avec le vocabulaire métier ;
- pas de DSL de recherche complexe ;
- validations propres sur les valeurs de filtre.

**Livrable** : convention de filtrage documentée.

---

### 8. Aligner les réponses d’erreur sur P1.003

Toutes les erreurs REST doivent réutiliser le format d’erreur standard déjà défini.

À rappeler dans la documentation :

- `400` validation
- `401` non authentifié
- `403` accès refusé
- `404` ressource absente
- `409` conflit métier
- `500` erreur technique

Le contrat doit être commun à tous les endpoints.

**Livrable** : rappel du contrat d’erreur REST commun.

---

### 9. Documenter les schémas de requête et de réponse de base

Sans OpenAPI, il faut produire une documentation Markdown simple.

À documenter au minimum :

- un endpoint `POST`
- un endpoint `GET`
- exemples de requête
- exemples de réponse
- exemples d’erreur

Cible idéale :
- le domaine `parking`, s’il est déjà en cours d’implémentation

**Livrable** : documentation Markdown d’un endpoint d’exemple de bout en bout.

---

### 10. Créer un document de référence REST dans le dépôt

Créer un fichier du type :

- `docs/rest-contract.md`

Ce document doit regrouper :

- règles de nommage d’URL ;
- versionnement ;
- identifiants publics ;
- pagination ;
- tri ;
- filtrage ;
- réponses de succès ;
- réponses d’erreur ;
- exemples concrets.

**Livrable** : document de référence REST versionné dans Git.

---

### 11. Appliquer ces conventions à un premier endpoint

Les conventions ne doivent pas rester théoriques.

Il faut les appliquer sur au moins un endpoint concret, idéalement :

- `POST /api/v1/parkings`
- `GET /api/v1/parkings/{publicId}`
- éventuellement `GET /api/v1/parkings?active=true`

Points à vérifier :

- URL conforme ;
- usage de `publicId` ;
- réponses cohérentes ;
- erreurs conformes ;
- documentation alignée.

**Livrable** : premier endpoint conforme aux conventions.

---

### 12. Écrire les tests associés

Tests minimum recommandés :

- validation des routes et statuts HTTP ;
- format de réponse attendu ;
- format d’erreur conforme à P1.003 ;
- comportement des filtres simples ;
- comportement de la pagination si déjà activée.

**Livrable** : tests web assurant le respect du contrat.

---

## Ordre conseillé de réalisation

1. Définir la convention d’URL
2. Définir le versionnement
3. Définir la règle des identifiants publics
4. Définir les conventions de réponse de succès
5. Définir pagination / tri / filtrage
6. Documenter le contrat d’erreur
7. Rédiger `docs/rest-contract.md`
8. Appliquer le contrat à un premier endpoint
9. Écrire les tests
10. Vérifier la cohérence globale

---

## Structure documentaire suggérée

```text
docs/
├── rest-contract.md
└── examples/
    └── parking-endpoints.md
```

---

## Définition de terminé

La tâche P1.006 est terminée si :

- les conventions communes du contrat REST sont définies ;
- les règles de pagination, tri, filtrage, identifiants publics et versionnement sont documentées ;
- le contrat d’erreur P1.003 est intégré à la documentation REST ;
- au moins un endpoint est documenté de bout en bout sans OpenAPI ;
- au moins un endpoint implémente effectivement ces conventions ;
- les tests valident le contrat minimal.

---

## Recommandations de mise en œuvre

- rester simple ;
- ne pas surdocumenter trop tôt ;
- choisir une seule convention et s’y tenir ;
- éviter les variations d’un endpoint à l’autre ;
- garder la documentation REST proche du code ;
- réviser la documentation à chaque évolution de contrat.

---

## Prochaine étape logique après P1.006

Une fois P1.006 terminé, la suite naturelle pourra être :

- étendre ces conventions aux autres ressources métier ;
- documenter progressivement chaque endpoint ;
- réintroduire OpenAPI plus tard si le besoin réapparaît ;
- automatiser certains contrôles de contrat si nécessaire.
