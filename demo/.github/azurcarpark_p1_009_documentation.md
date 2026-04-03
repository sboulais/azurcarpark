# Roadmap P1.009 — Cas d’usage de création et de désactivation d’un site

## Référence backlog

- **Tâche** : P1.009
- **User story associée** : US-01
- **Domaine** : Référentiel
- **Libellé** : Implémenter le cas d’usage de création et de désactivation d’un site

---

## Travail attendu

Le backlog prévoit explicitement :

- implémenter le service métier de création de site avec validations des champs obligatoires ;
- implémenter la désactivation logique d’un site au lieu d’une suppression physique ;
- exposer les endpoints REST de création, consultation et désactivation.

---

## Règles de gestion à couvrir

Les règles backlog à respecter sont :

- un site complet est créé et consultable via l’API ;
- la création d’un doublon renvoie un conflit métier ;
- la désactivation conserve l’historique ;
- la suppression physique est interdite.

---

## Critères de terminé du backlog

La tâche est terminée si :

- un site complet est créé et consultable via l’API ;
- la création d’un doublon renvoie un conflit métier ;
- la désactivation conserve l’historique et interdit la suppression physique.

---

## Objectif

Mettre en place le premier cas d’usage métier complet autour du **site de parking** afin de disposer :

- d’un service applicatif de création ;
- d’un service applicatif de désactivation logique ;
- d’un endpoint REST de création ;
- d’un endpoint REST de consultation ;
- d’un endpoint REST de désactivation ;
- d’une intégration complète avec les conventions REST, sécurité, audit et gestion d’erreurs déjà en place.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- MySQL ;
- Flyway via Maven ;
- gestion d’erreurs standardisée en P1.003 ;
- sécurité en P1.004 ;
- audit en P1.005 ;
- conventions REST en P1.006 ;
- observabilité en P1.007 ;
- modèle persistant du site de parking en P1.008.

P1.009 vient au-dessus de P1.008 pour transformer le modèle de persistance en **cas d’usage métier exploitable par API**.

---

## Décision d’architecture recommandée

Le cas d’usage doit être structuré selon les principes suivants :

- logique métier portée par un service applicatif dans `azurcarpark-referentiel` ;
- persistance gérée par le repository créé en P1.008 ;
- exposition REST dans `azurcarpark-boot` ;
- DTO d’entrée et de sortie dédiés ;
- désactivation logique via un statut actif/inactif, sans suppression physique ;
- erreurs métier explicites ;
- audit et traçabilité intégrés ;
- contrats REST conformes à `docs/rest-contract.md`.

---

## Roadmap détaillée

### 1. Vérifier les prérequis de P1.008

Avant toute implémentation métier, vérifier que :

- la migration Flyway du site est en place ;
- `ParkingSiteEntity` existe ;
- `ParkingSiteRepository` fonctionne ;
- l’unicité du code site est garantie ;
- les champs d’audit sont présents ;
- le champ de statut ou d’activation permet la désactivation logique.

Si ce n’est pas le cas, compléter P1.008 avant d’aller plus loin.

**Livrable** : socle persistant du site validé.

---

### 2. Stabiliser le modèle métier du site

Vérifier les champs fonctionnels attendus pour le cas d’usage.

Minimum recommandé :

- `publicId`
- `code`
- `name`
- `isActive`

Éventuellement selon votre modèle :
- adresse ;
- ville ;
- timezone ;
- autres champs de référentiel

L’important est de définir ce qu’est un **site complet** pour le périmètre actuel.

**Livrable** : modèle métier du site stabilisé.

---

### 3. Définir les validations métier de création

La création doit au minimum vérifier :

- présence des champs obligatoires ;
- unicité du code site ;
- cohérence des valeurs métier si nécessaire ;
- statut actif par défaut à la création.

Exemples de validations minimales :

- `code` obligatoire
- `name` obligatoire
- `code` non déjà utilisé

La validation doit être répartie correctement entre :
- validation de requête (`@Valid`) ;
- validation métier dans le service.

**Livrable** : règles de validation documentées et implémentées.

---

### 4. Créer les DTO REST

Créer les DTO nécessaires au cas d’usage.

### DTO d’entrée recommandés
- `CreateParkingSiteRequest`
- `DeactivateParkingSiteRequest` si vous voulez un body explicite, sinon non nécessaire

### DTO de sortie recommandés
- `ParkingSiteResponse`

Exemple de champs pour `CreateParkingSiteRequest` :
- `code`
- `name`

Exemple de champs pour `ParkingSiteResponse` :
- `publicId`
- `code`
- `name`
- `active`

**Livrable** : DTO d’entrée / sortie du cas d’usage.

---

### 5. Créer le mapper

Créer un mapper dédié pour :

- construire l’entité à partir de la requête ;
- transformer l’entité en réponse API.

Recommandation pour la V1 :
- mapper manuel simple

**Livrable** : `ParkingSiteMapper`

---

### 6. Implémenter le service de création

Créer le service applicatif de création.

Responsabilités minimales :

- vérifier l’unicité du code ;
- générer `publicId` ;
- initialiser l’état actif ;
- persister l’entité ;
- déclencher l’audit fonctionnel si le socle est en place ;
- retourner une vue exploitable du site créé.

Exception métier recommandée :
- `ParkingSiteCodeAlreadyExistsException`

**Livrable** : service de création opérationnel.

---

### 7. Implémenter le service de consultation

Créer le service applicatif de consultation.

Responsabilités minimales :

- recherche par `publicId` ;
- retour d’une réponse métier/API ;
- exception explicite si absent.

Exception métier recommandée :
- `ParkingSiteNotFoundException`

**Livrable** : service de consultation opérationnel.

---

### 8. Implémenter le service de désactivation logique

Créer le service de désactivation.

Responsabilités minimales :

- retrouver le site par `publicId` ;
- vérifier qu’il existe ;
- le passer en inactif ;
- mettre à jour les champs d’audit ;
- ne jamais le supprimer physiquement ;
- éventuellement rendre l’opération idempotente si le site est déjà inactif.

La règle métier clé est :

- la désactivation remplace la suppression physique.

**Livrable** : service de désactivation logique opérationnel.

---

### 9. Interdire la suppression physique dans la conception

La tâche impose que la suppression physique ne soit pas autorisée.

Concrètement, cela implique :

- ne pas exposer de `DELETE` physique ;
- ne pas coder de service de suppression physique ;
- documenter clairement que la désactivation est la seule opération autorisée ;
- si nécessaire, éviter l’usage direct de méthodes destructives dans le service métier.

Le repository Spring Data aura toujours `delete(...)`, mais il ne doit pas être utilisé dans le cas d’usage.

**Livrable** : règle de non-suppression physique respectée.

---

### 10. Exposer les endpoints REST

Créer les endpoints suivants :

### Création
```text
POST /api/v1/parking-sites
```

### Consultation
```text
GET /api/v1/parking-sites/{publicId}
```

### Désactivation
Deux options possibles :

#### Option A — endpoint explicite métier
```text
POST /api/v1/parking-sites/{publicId}/deactivate
```

#### Option B — mise à jour partielle
```text
PATCH /api/v1/parking-sites/{publicId}
```

### Recommandation
Pour la démo et la lisibilité métier, privilégier :

```text
POST /api/v1/parking-sites/{publicId}/deactivate
```

**Livrable** : contrôleur REST opérationnel.

---

### 11. Intégrer les conventions REST de P1.006

Les endpoints du site doivent respecter :

- préfixe `/api/v1`
- usage de `publicId`
- réponses JSON homogènes
- format d’erreur P1.003
- sécurité conforme à P1.004

Créer ou compléter la documentation de l’endpoint dans `docs/` si nécessaire.

**Livrable** : endpoints conformes aux conventions REST du projet.

---

### 12. Intégrer la sécurité

Définir les autorisations minimales.

Recommandation :

- consultation : rôles de lecture autorisés
- création : rôles d’écriture autorisés
- désactivation : rôles d’écriture ou d’administration autorisés

L’objectif est de garder la cohérence avec P1.004.

**Livrable** : accès sécurisés et cohérents.

---

### 13. Intégrer l’audit et les logs

Le cas d’usage doit produire :

- des champs d’audit mis à jour sur l’entité ;
- une trace d’audit fonctionnel pour création et désactivation si le socle P1.005 est déjà branché ;
- des logs corrélés avec `correlationId`.

**Livrable** : traçabilité de base du cas d’usage.

---

### 14. Écrire les tests de service

Tests minimum recommandés :

#### Création
- création réussie
- rejet si code déjà existant

#### Consultation
- lecture d’un site existant
- exception si site absent

#### Désactivation
- désactivation réussie
- site déjà inactif selon la règle retenue
- exception si site absent
- vérification qu’aucune suppression physique n’est faite

**Livrable** : tests unitaires / métier du service.

---

### 15. Écrire les tests web

Tests REST minimum :

#### POST création
- `201 Created` si création valide
- `400` si requête invalide
- `409` si doublon de code
- `401` si non authentifié
- `403` si rôle insuffisant

#### GET consultation
- `200 OK` si la ressource existe
- `404` si absente
- `401` / `403` selon le contexte sécurité

#### POST désactivation
- `200 OK` ou `204 No Content` selon votre convention
- vérification que le site devient inactif
- `404` si absent
- `401` / `403` selon le contexte sécurité

**Livrable** : tests web du cas d’usage.

---

### 16. Vérifier l’intégration complète

Valider la chaîne complète :

1. migration Flyway exécutée
2. application démarrée
3. création via API
4. consultation via API
5. désactivation via API
6. doublon correctement rejeté
7. suppression physique absente du parcours métier

**Livrable** : validation intégrée du cas d’usage.

---

## Ordre conseillé de réalisation

1. Vérifier P1.008
2. Stabiliser le modèle métier du site
3. Créer les DTO
4. Créer le mapper
5. Implémenter le service de création
6. Implémenter le service de consultation
7. Implémenter le service de désactivation
8. Créer le contrôleur REST
9. Brancher sécurité, audit et logs
10. Écrire les tests service
11. Écrire les tests web
12. Valider l’intégration complète

---

## Structure Java suggérée

```text
azurcarpark-referentiel
└── src/main/java/com/azurcarpark/demo/referentiel/
    ├── domain/
    │   └── ParkingSiteEntity.java
    ├── repository/
    │   └── ParkingSiteRepository.java
    ├── service/
    │   └── ParkingSiteService.java
    ├── web/
    │   ├── dto/
    │   │   ├── CreateParkingSiteRequest.java
    │   │   └── ParkingSiteResponse.java
    │   └── mapper/
    │       └── ParkingSiteMapper.java
    └── exception/
        ├── ParkingSiteCodeAlreadyExistsException.java
        └── ParkingSiteNotFoundException.java
```

Et côté exposition REST :

```text
azurcarpark-boot
└── src/main/java/com/azurcarpark/demo/
    └── web/
        └── ParkingSiteController.java
```

---

## Définition de terminé

La tâche P1.009 est terminée si :

- le service de création de site fonctionne ;
- le service de consultation fonctionne ;
- le service de désactivation logique fonctionne ;
- un site complet est créé et consultable via l’API ;
- un doublon de code renvoie un conflit métier ;
- la suppression physique n’est pas utilisée ;
- les tests principaux passent ;
- les conventions REST, sécurité, audit et erreurs sont respectées.

---

## Recommandations de mise en œuvre

- garder la désactivation explicite et lisible ;
- ne pas introduire trop tôt une mise à jour complète ;
- ne pas exposer l’entité JPA directement ;
- utiliser des exceptions métier explicites ;
- traiter `publicId` comme identifiant externe principal ;
- garder le cas d’usage vertical, simple et démontrable.

---

## Prochaine étape logique après P1.009

Une fois P1.009 terminé, la suite naturelle pourra être :

- enrichir le modèle du site ;
- introduire la mise à jour contrôlée du site ;
- rattacher les zones, capacités ou horaires ;
- décliner le même pattern sur les autres référentiels métier.
