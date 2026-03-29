# Conventions de développement — azurcarpark

## 1. Objet

Ce document définit les conventions de nommage, d’organisation du code et de structuration technique du projet **azurcarpark**. Il a pour objectif de garantir la cohérence du code source, de faciliter la maintenance et de limiter les divergences entre développeurs.

Ces conventions s’appliquent à l’ensemble du projet.

---

## 2. Identité technique du projet

- **Nom du projet** : `azurcarpark`
- **Style d’architecture** : monolithe modulaire
- **Socle technique** : Java, Spring Boot, MySQL, Maven
- **Package racine unique** : `com.azurcarpark.demo`

Le package racine `com.azurcarpark.demo` est obligatoire pour tout nouveau code Java produit dans le cadre du projet.

---

## 3. Conventions Maven

### 3.1 Parent Maven

Le projet est structuré autour d’un parent Maven unique :

- `azurcarpark-parent`

Ce parent centralise :

- les versions communes ;
- la configuration des plugins ;
- la liste des modules ;
- les propriétés de build ;
- les conventions de compilation.

### 3.2 Modules Maven

Les modules autorisés sont :

- `azurcarpark-common`
- `azurcarpark-securite`
- `azurcarpark-referentiel`
- `azurcarpark-abonnements`
- `azurcarpark-reservations`
- `azurcarpark-finance`
- `azurcarpark-integration`
- `azurcarpark-boot`

### 3.3 Règles de nommage Maven

- Tous les `artifactId` utilisent le préfixe `azurcarpark-`.
- Les noms de modules sont en minuscules et séparés par des tirets.
- Aucun module ne doit être nommé selon un contexte temporaire ou un sprint.
- Le suffixe d’un module doit décrire un domaine métier ou une responsabilité transverse.

Exemples valides :

- `azurcarpark-finance`
- `azurcarpark-integration`

Exemples interdits :

- `azurcarpark-module1`
- `azurcarpark-test-final`
- `azurcarpark-newversion`

---

## 4. Conventions de packages Java

## 4.1 Package racine

Le package racine imposé est :

```text
com.azurcarpark.demo
```

Aucun autre package racine n’est autorisé dans le projet.

### 4.2 Packages par module

Chaque module utilise un sous-package propre sous le package racine.

Exemples :

```text
com.azurcarpark.demo.common
com.azurcarpark.demo.securite
com.azurcarpark.demo.referentiel
com.azurcarpark.demo.abonnements
com.azurcarpark.demo.reservations
com.azurcarpark.demo.finance
com.azurcarpark.demo.integration
com.azurcarpark.demo.boot
```

### 4.3 Structure interne recommandée

Dans chaque module métier, la structure cible est la suivante :

```text
com.azurcarpark.demo.<module>.api
com.azurcarpark.demo.<module>.application
com.azurcarpark.demo.<module>.domain
com.azurcarpark.demo.<module>.infrastructure
```

Lorsque nécessaire, les packages suivants peuvent être ajoutés de manière contrôlée :

```text
com.azurcarpark.demo.<module>.web
com.azurcarpark.demo.<module>.batch
com.azurcarpark.demo.<module>.config
```

### 4.4 Règles d’usage

- Le package `domain` contient le cœur métier.
- Le package `application` orchestre les cas d’usage.
- Le package `infrastructure` contient les adaptateurs techniques.
- Le package `api` expose les contrats publics du module.
- Le package `web` contient les contrôleurs REST uniquement si ce choix est retenu.
- La logique métier ne doit jamais être codée dans les contrôleurs REST.
- Les dépendances entre modules doivent rester explicites et limitées.

---

## 5. Conventions de nommage Java

### 5.1 Classes

Les classes sont nommées en **PascalCase**.

Exemples :

- `ParkingEntity`
- `ReservationController`
- `SubscriptionService`
- `InvoiceMapper`

### 5.2 Interfaces

Les interfaces métier ou techniques sont nommées en **PascalCase** sans préfixe `I`.

Exemples :

- `ReservationRepository`
- `BillingPolicy`
- `PartnerClient`

Interdit :

- `IReservationRepository`
- `IBillingPolicy`

### 5.3 Méthodes et attributs

Les méthodes et attributs sont nommés en **camelCase**.

Exemples :

- `createReservation`
- `cancelSubscription`
- `publicId`
- `createdAt`

### 5.4 Constantes

Les constantes sont nommées en **UPPER_SNAKE_CASE**.

Exemples :

- `DEFAULT_PAGE_SIZE`
- `MAX_RESERVATION_DURATION_HOURS`

### 5.5 Enums

- Le nom du type enum est en `PascalCase`.
- Les valeurs sont en `UPPER_SNAKE_CASE`.

Exemple :

```java
public enum ReservationStatus {
    PENDING,
    CONFIRMED,
    CANCELLED
}
```

## 5 bis. Conventions de codage Java
- Le code doit être optimisé et pleinement exploiter la syntax de Java 21.
- Les classes et les méthodes doivent être documentés.
- Grouper les imports, en premier les imports de Java standard, puis les imports de tiers, et enfin les imports du projet.

---

## 6. Suffixes et conventions de classes par responsabilité

Les suffixes suivants doivent être utilisés de manière homogène.

### 6.1 Couche web / API

- `Controller` pour les contrôleurs REST
- `Request` pour les DTO d’entrée
- `Response` pour les DTO de sortie

Exemples :

- `ReservationController`
- `CreateReservationRequest`
- `ReservationResponse`

### 6.2 Couche applicative

- `Service` pour les services applicatifs
- `UseCase` si le projet adopte explicitement une modélisation par cas d’usage
- `Command` pour les commandes d’entrée
- `Result` pour les résultats applicatifs

Exemples :

- `CreateSubscriptionService`
- `CancelReservationCommand`
- `GenerateInvoiceResult`

### 6.3 Couche domaine

- `Policy` pour les règles métier complexes
- `DomainService` uniquement si une logique métier ne peut pas être portée naturellement par une entité ou une valeur métier
- `Event` pour les événements métier

Exemples :

- `CancellationPolicy`
- `PricingPolicy`
- `SubscriptionRenewedEvent`

### 6.4 Couche infrastructure

- `Entity` pour les entités JPA si elles sont distinguées du modèle métier
- `JpaRepository` ou `RepositoryAdapter` pour les implémentations techniques
- `Mapper` pour les transformations entre couches
- `Config` pour les configurations Spring

Exemples :

- `ParkingEntity`
- `ReservationJpaRepository`
- `InvoiceMapper`
- `SecurityConfig`

---

## 7. Conventions SQL et base de données

### 7.1 Nommage des tables

Les tables SQL sont nommées en **snake_case** singulier ou quasi-singulier stable selon la convention retenue par le projet. Pour ce projet, la convention recommandée est l’usage d’un nom métier simple en **snake_case**.

Exemples :

- `parking_site`
- `subscription_contract`
- `reservation`
- `invoice`
- `partner_exchange`

### 7.2 Nommage des colonnes

Les colonnes sont nommées en **snake_case**.

Exemples :

- `id`
- `public_id`
- `created_at`
- `updated_at`
- `parking_id`
- `subscription_contract_id`

### 7.3 Clés et contraintes

- Clé primaire : `id`
- Clé fonctionnelle exposable : `public_id`
- Clé étrangère : `<nom_objet>_id`
- Contrainte unique : `uk_<table>_<champ>`
- Clé étrangère : `fk_<table>_<table_reference>`
- Index : `idx_<table>_<champ>`

Exemples :

- `uk_subscription_contract_public_id`
- `fk_reservation_parking_site`
- `idx_invoice_created_at`

### 7.4 Colonnes techniques recommandées

Les tables métiers doivent contenir, sauf justification contraire :

- `id`
- `public_id`
- `created_at`
- `updated_at`

Selon les besoins :

- `created_by`
- `updated_by`
- `version`
- `status`

---

## 8. Conventions REST

### 8.1 Langue et style

L’API REST doit utiliser des noms de ressources en **anglais**, au pluriel, cohérents et stables.

Exemples :

- `/api/v1/parkings`
- `/api/v1/subscriptions`
- `/api/v1/reservations`
- `/api/v1/invoices`

### 8.2 Règles de construction des URI

- Les URI sont en minuscules.
- Les segments sont séparés par des tirets si nécessaire.
- Les verbes ne doivent pas apparaître dans les noms de ressources, sauf cas d’action métier exceptionnelle.
- La version d’API doit être visible dans l’URI.

Exemples recommandés :

- `GET /api/v1/reservations/{reservationId}`
- `POST /api/v1/subscriptions`
- `GET /api/v1/parkings/{parkingId}/zones`

Exemples à éviter :

- `POST /api/createReservation`
- `GET /api/getAllInvoices`

### 8.3 Format des objets JSON

Les propriétés JSON doivent être en **camelCase**.

Exemples :

```json
{
  "publicId": "RES-2026-000123",
  "parkingSiteId": "SITE-001",
  "startAt": "2026-04-02T08:00:00Z"
}
```

---

## 9. Conventions de configuration

### 9.1 Profils d’exécution

Les profils Spring autorisés sont :

- `dev`
- `test`
- `recette`
- `prod`

Aucun profil temporaire ne doit être créé sans validation d’équipe.

### 9.2 Fichiers de configuration

Les noms attendus sont :

- `application.yml`
- `application-dev.yml`
- `application-test.yml`
- `application-recette.yml`
- `application-prod.yml`

### 9.3 Configuration externalisée

Les secrets et paramètres d’environnement doivent être externalisés.

Interdit :

- mots de passe en clair dans le code ;
- secrets versionnés dans Git ;
- URLs de production codées en dur dans les classes Java.

Obligatoire :

- usage de variables d’environnement ou de gestionnaire de secrets ;
- utilisation de `@ConfigurationProperties` pour les blocs de configuration structurés.

---

## 10. Conventions de tests

### 10.1 Nommage

Les classes de tests doivent reprendre le nom de la classe testée.

Exemples :

- `ReservationServiceTest`
- `ReservationControllerIT`
- `InvoiceMapperTest`

### 10.2 Suffixes recommandés

- `Test` pour les tests unitaires
- `IT` pour les tests d’intégration

### 10.3 Organisation

Les tests doivent reproduire la structure des packages de production.

Exemple :

```text
src/test/java/com/azurcarpark/demo/reservations/application/ReservationServiceTest.java
```

---

## 11. Conventions Git et documentation

### 11.1 Branches

Convention recommandée :

- `feature/<identifiant>-<description-courte>`
- `bugfix/<identifiant>-<description-courte>`
- `hotfix/<identifiant>-<description-courte>`

Exemples :

- `feature/P1-001-structure-projet`
- `bugfix/P1-017-fix-reservation-overlap`

### 11.2 Commits

Les messages de commit doivent être explicites.

Exemples :

- `feat: create multi-module Maven structure`
- `fix: prevent reservation overlap on same parking zone`
- `docs: add project naming conventions`

### 11.3 Documentation

Toute convention nouvelle ou dérogation validée doit être tracée dans la documentation du dépôt.

---

## 12. Règles de conception complémentaires

- Une responsabilité métier ne doit appartenir qu’à un seul module.
- Les modules ne doivent pas se dépendre mutuellement en boucle.
- La logique métier doit être testable sans dépendre de la couche web.
- Le module `integration` ne doit pas porter la logique métier de fond.
- Le module `common` doit rester minimal.
- Le module `boot` assemble l’application, mais ne doit pas concentrer toute la logique métier.

---

## 13. Éléments à valider en revue de code

Lors d’une revue, les points suivants doivent être contrôlés :

- respect du package racine `com.azurcarpark.demo` ;
- respect de la structure par module ;
- respect des suffixes de classes ;
- absence de secrets dans le code ;
- nommage SQL conforme ;
- API REST cohérente et versionnée ;
- absence de logique métier dans les contrôleurs ;
- dépendances inter-modules justifiées.

---

## 14. Décision applicable à partir de ce document

À compter de l’adoption de ce document, toute nouvelle contribution au projet **azurcarpark** devra respecter les conventions définies ci-dessus.

Toute exception devra être explicitement justifiée et validée lors d’une revue technique.
