# Roadmap P1.005 — Socle d’audit technique et fonctionnel

## Référence backlog

- **Tâche** : P1.005
- **User story associée** : US-21
- **Libellé** : Mettre en place le socle d’audit technique et fonctionnel

---

## Objectif

Mettre en place un socle d’audit permettant de :

- tracer les opérations métier sensibles ;
- conserver des métadonnées d’audit communes sur les entités critiques ;
- corréler les événements techniques et fonctionnels avec un identifiant de requête ;
- préparer l’exploitation, le diagnostic et l’audit applicatif.

Ce socle doit rester simple, cohérent avec l’architecture actuelle d’**azurcarpark**, et réutilisable dans les modules métier futurs.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- MySQL ;
- Flyway via Maven ;
- un socle d’erreurs standardisé en **P1.003** ;
- un socle sécurité / authentification / autorisation en **P1.004**.

Le socle d’audit doit s’intégrer proprement à cet existant.

---

## Travail attendu (backlog)

Le backlog prévoit explicitement :

- définir les champs d’audit communs sur les entités principales ;
- journaliser les opérations sensibles : création, modification de statut, émission financière, rejeu de flux ;
- corréler les logs techniques et fonctionnels avec un identifiant de requête.

---

## Périmètre fonctionnel

### Inclus
- champs d’audit techniques sur les entités critiques ;
- mécanisme de peuplement automatique de ces champs ;
- émission de traces d’audit sur opérations sensibles ;
- corrélation technique/fonctionnelle via un identifiant de requête ;
- tests de base du socle.

### Exclu à ce stade
- audit réglementaire avancé ;
- historisation complète de toutes les versions d’entité ;
- traçabilité distribuée complexe ;
- stockage dédié d’événements dans un système externe ;
- interface de consultation d’audit.

---

## Décision d’architecture recommandée

Le socle d’audit doit s’appuyer sur deux niveaux complémentaires :

### 1. Audit de persistance
Pour les entités critiques, ajouter des champs standards :

- `created_at`
- `updated_at`
- `created_by`
- `updated_by`

Ces champs sont portés par les entités JPA sensibles et alimentés automatiquement.

### 2. Audit événementiel fonctionnel
Pour les opérations sensibles, émettre une trace d’audit structurée contenant :

- type d’événement ;
- entité concernée ;
- identifiant fonctionnel ;
- utilisateur ;
- date/heure ;
- identifiant de corrélation ;
- résultat.

Cette trace peut être :
- loggée de manière structurée dans un premier temps ;
- éventuellement persistée ou externalisée plus tard.

---

## Roadmap détaillée

### 1. Identifier les entités critiques

Lister les entités qui doivent porter immédiatement les champs d’audit.

Cibles probables à court terme :

- `ParkingEntity`
- entités d’abonnement
- entités de réservation
- entités financières
- entités de flux / intégration si pertinentes

Pour la première itération, il est acceptable de commencer par les entités déjà présentes.

**Livrable** : liste des entités auditées en V1.

---

### 2. Définir le modèle commun d’audit sur les entités

Créer un socle réutilisable pour les champs d’audit.

Deux approches possibles :

- une classe de base `@MappedSuperclass`
- un bloc de champs répété si le périmètre est encore très limité

Recommandation :
- utiliser une `@MappedSuperclass` du type `AuditableEntity`

Champs recommandés :

- `createdAt`
- `updatedAt`
- `createdBy`
- `updatedBy`

Types recommandés :

- `Instant` pour les dates
- `String` pour les identifiants utilisateur techniques

**Livrable** : classe de base d’audit JPA.

---

### 3. Mettre en place l’alimentation automatique des champs

Configurer le mécanisme JPA / Spring Data permettant d’alimenter :

- `created_at`
- `updated_at`
- `created_by`
- `updated_by`

Recommandation :
- utiliser **Spring Data JPA Auditing**
- activer l’auditing via configuration
- fournir un `AuditorAware<String>`

Le fournisseur d’auditeur doit :

- retourner l’utilisateur authentifié si disponible ;
- retourner une valeur technique par défaut si aucun utilisateur n’est connu, par exemple `system`.

**Livrable** :
- activation JPA auditing ;
- `AuditorAware<String>` ;
- peuplement automatique vérifié.

---

### 4. Définir la convention des événements d’audit fonctionnel

Créer une convention stable pour les événements d’audit métier.

Champs recommandés :

- `eventType`
- `domain`
- `entityType`
- `entityId`
- `entityPublicId`
- `action`
- `performedBy`
- `performedAt`
- `correlationId`
- `outcome`
- `message`

Types d’événements à prévoir en V1 :

- création d’entité sensible ;
- modification de statut ;
- émission financière ;
- rejeu de flux ;
- autre opération à risque métier.

**Livrable** : convention d’événement d’audit fonctionnel.

---

### 5. Créer le composant applicatif d’audit

Créer un composant central, par exemple :

- `AuditService`
- ou `FunctionalAuditService`

Rôle :

- recevoir les événements d’audit fonctionnel ;
- normaliser leur structure ;
- les journaliser proprement ;
- préparer une éventuelle évolution vers une persistance dédiée.

Dans la V1, il est acceptable que ce composant :
- produise uniquement un log structuré.

**Livrable** : service d’audit fonctionnel centralisé.

---

### 6. Définir les opérations sensibles à tracer

Le backlog mentionne explicitement :

- création ;
- modification de statut ;
- émission financière ;
- rejeu de flux.

Il faut donc identifier dans le code :

- quels services applicatifs déclenchent ces événements ;
- à quel moment les tracer ;
- quelles métadonnées inclure.

Principe recommandé :
- journaliser l’événement à la fin d’une opération métier réussie ;
- prévoir un format distinct ou un outcome spécifique en cas d’échec si nécessaire.

**Livrable** : liste des cas d’usage audités en V1.

---

### 7. Corréler les logs techniques et fonctionnels

Mettre en place un identifiant de requête / corrélation.

Recommandation :

- générer ou récupérer un `correlationId` à l’entrée HTTP ;
- le stocker dans le **MDC** ;
- le réutiliser dans :
  - les logs techniques ;
  - les logs de sécurité ;
  - les logs d’audit fonctionnel.

Mécanisme recommandé :
- un filtre servlet Spring (`OncePerRequestFilter`)

Comportement attendu :
- si un identifiant est fourni par le client, le reprendre si la politique le permet ;
- sinon, en générer un ;
- le renvoyer éventuellement dans la réponse HTTP.

**Livrable** :
- filtre de corrélation ;
- `correlationId` disponible dans les logs.

---

### 8. Intégrer le socle avec P1.004

Puisque P1.004 a mis en place l’authentification, le socle d’audit doit exploiter cette information.

À faire :

- récupérer l’utilisateur courant via le contexte de sécurité ;
- l’utiliser pour `created_by`, `updated_by` et `performedBy` ;
- prévoir un fallback technique si aucun principal n’est disponible.

**Livrable** : intégration audit / sécurité.

---

### 9. Définir la convention de log pour l’audit fonctionnel

En complément de la convention de logs sécurité, définir un format stable pour les logs d’audit fonctionnel.

Exemple de format :

```text
AUDIT_EVENT=<type> domain=<domain> entityType=<entity> entityId=<id> user=<user> outcome=<outcome> correlationId=<id> message="<message>"
```

Exemple :

```text
AUDIT_EVENT=ENTITY_CREATED domain=REFERENTIEL entityType=PARKING entityId=PK-001 user=manager outcome=SUCCESS correlationId=abc123 message="Création d’un parking"
```

**Livrable** : convention de log audit.

---

### 10. Écrire les tests

Tests minimum recommandés :

#### Tests d’audit de persistance
- création d’une entité → `createdAt`, `updatedAt`, `createdBy`, `updatedBy` renseignés ;
- modification d’une entité → `updatedAt` et `updatedBy` mis à jour.

#### Tests d’audit fonctionnel
- une opération métier sensible émet une trace exploitable ;
- le `correlationId` est propagé ;
- l’utilisateur est correctement repris quand il est authentifié.

#### Tests du filtre de corrélation
- un identifiant est généré si absent ;
- un identifiant existant est repris si conforme à la politique définie.

**Livrable** : tests automatiques du socle.

---

## Ordre conseillé de réalisation

1. Identifier les entités critiques
2. Créer la base JPA d’audit
3. Activer Spring Data JPA Auditing
4. Implémenter `AuditorAware`
5. Ajouter les champs sur les premières entités
6. Définir la convention d’audit fonctionnel
7. Créer `AuditService`
8. Mettre en place le filtre de corrélation
9. Brancher l’audit sur une première opération sensible
10. Écrire les tests
11. Documenter le fonctionnement

---

## Structure Java suggérée

```text
com.azurcarpark.demo.common.audit
├── config
│   └── JpaAuditingConfig
├── model
│   ├── AuditableEntity
│   └── AuditEvent
├── service
│   └── AuditService
├── web
│   └── CorrelationIdFilter
└── support
    ├── AuditorAwareImpl
    └── CorrelationIdHolder
```

Cette structure est indicative. Vous pouvez l’adapter selon l’organisation réelle des modules.

---

## Définition de terminé

La tâche P1.005 est terminée si :

- les entités critiques portent `created_at`, `updated_at`, `created_by` et `updated_by` ;
- ces champs sont alimentés automatiquement ;
- au moins une opération métier sensible génère une trace d’audit exploitable ;
- les logs techniques et fonctionnels sont corrélés avec un identifiant de requête ;
- les tests valident la persistance ou l’émission des événements d’audit.

---

## Recommandations de mise en œuvre

- commencer simple ;
- ne pas surconcevoir une plateforme d’audit complète trop tôt ;
- privilégier un socle réutilisable ;
- réutiliser le contexte sécurité existant ;
- garder une convention stable pour les événements ;
- documenter clairement le `correlationId`.

---

## Prochaine étape logique après P1.005

Une fois P1.005 terminé, la suite naturelle pourra être :

- étendre l’audit à davantage de cas d’usage métier ;
- introduire une persistance dédiée des événements d’audit si nécessaire ;
- enrichir les logs et la supervision ;
- exploiter ce socle dans les modules finance et intégration.
