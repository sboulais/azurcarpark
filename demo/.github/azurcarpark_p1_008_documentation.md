# Roadmap P1.008 — Migration Flyway et modèle JPA du site de parking

## Référence backlog

- **Tâche** : P1.008
- **User story associée** : US-01
- **Domaine** : Référentiel
- **Libellé** : Créer la migration Flyway et le modèle JPA du site de parking

---

## Travail attendu

Le backlog prévoit explicitement :

- créer la table du site de parking avec code, libellé, statut et champs d’audit ;
- poser les contraintes d’unicité sur le code site ;
- créer l’entité JPA et le repository correspondant.

---

## Règles de gestion à couvrir

Les règles backlog à respecter sont :

- le code du site est unique dans tout le référentiel ;
- la suppression physique n’est pas autorisée une fois le site référencé.

---

## Critères de terminé du backlog

La tâche est terminée si :

- la migration Flyway s’exécute sans erreur sur MySQL ;
- l’unicité du code site est garantie en base ;
- le repository permet les opérations de lecture et d’écriture attendues.

---

## Objectif

Mettre en place le premier modèle persistant du **site de parking** afin de disposer :

- d’une table de référence en base ;
- d’un mapping JPA propre ;
- d’un repository Spring Data exploitable ;
- d’un socle cohérent avec les conventions déjà établies sur le projet `azurcarpark`.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- MySQL ;
- migrations **Flyway via Maven** ;
- conventions REST, sécurité, audit et observabilité déjà posées dans les tâches précédentes.

Cette tâche s’inscrit dans le module référentiel et pose le socle de persistance du **site de parking**.

---

## Décision d’architecture recommandée

Le **site de parking** doit être traité comme une entité métier de référentiel distincte du parking logique/global.

Le modèle recommandé comprend :

- une table dédiée `parking_site` ;
- un identifiant technique interne `id` ;
- un identifiant public exposable `public_id` ;
- un code métier unique `code` ;
- un libellé métier `name` ou `label` selon votre convention ;
- un statut actif/inactif ;
- les champs d’audit techniques ;
- un champ de version pour le verrouillage optimiste.

Le mapping JPA et le repository doivent être portés par le module :

- `azurcarpark-referentiel`

---

## Roadmap détaillée

### 1. Stabiliser le modèle de données du site de parking

Définir précisément la structure minimale de la table.

Champs recommandés :

- `id`
- `public_id`
- `code`
- `name` ou `label`
- `is_active`
- `created_at`
- `updated_at`
- `created_by`
- `updated_by`
- `version`

Questions à trancher avant implémentation :

- utiliser `name` ou `label` comme nom métier principal ;
- `public_id` au format UUID, code externe, ou identifiant technique exposable ;
- booléen `is_active` ou champ `status` textuel.

### Recommandation
Pour rester cohérent avec le reste du projet :

- `public_id`
- `code`
- `name`
- `is_active`

**Livrable** : modèle de table stabilisé.

---

### 2. Créer la migration Flyway

Créer une migration Flyway dédiée, par exemple :

```text
V2__create_table_parking_site.sql
```

ou selon votre historique réel de version.

La migration doit :

- créer la table `parking_site` ;
- créer la clé primaire ;
- créer les contraintes d’unicité ;
- créer les colonnes d’audit ;
- définir des types compatibles MySQL.

### Points à couvrir
- unicité de `code`
- éventuellement unicité de `public_id`
- valeurs par défaut si nécessaire
- cohérence avec les conventions SQL déjà retenues

**Livrable** : migration Flyway exécutable.

---

### 3. Garantir l’unicité du code site en base

La règle backlog impose que le code du site soit unique dans tout le référentiel.

Cela doit être garanti :

- au niveau base de données ;
- puis plus tard au niveau service métier si nécessaire.

À mettre dans la migration :

- contrainte `UNIQUE` sur `code`

Recommandation complémentaire :
- ajouter aussi l’unicité sur `public_id`

**Livrable** : contrainte d’unicité en base.

---

### 4. Intégrer les champs d’audit

Comme le projet a déjà introduit un socle d’audit, la table `parking_site` doit l’utiliser.

Champs attendus :

- `created_at`
- `updated_at`
- `created_by`
- `updated_by`
- `version`

Ces champs doivent être cohérents avec la convention définie en P1.005.

**Livrable** : audit technique intégré au schéma.

---

### 5. Créer l’entité JPA

Créer l’entité JPA dans le module `azurcarpark-referentiel`.

Points attendus :

- `@Entity`
- `@Table(name = "parking_site")`
- mapping explicite des colonnes
- `@Id`
- `@GeneratedValue`
- `@Column(unique = true)` si utile en complément de la base
- `@Version`

Si une classe de base d’audit existe déjà, l’entité doit l’étendre.

Types recommandés :

- `Long` pour `id`
- `String` pour `publicId`, `code`, `name`
- `boolean` ou `Boolean` pour `active`
- `Instant` ou type aligné avec le reste du projet pour les dates

**Livrable** : `ParkingSiteEntity.java`

---

### 6. Positionner le package cible

Le code doit être placé dans une structure lisible.

Exemple recommandé :

```text
com.azurcarpark.demo.referentiel.domain
com.azurcarpark.demo.referentiel.repository
```

ou une structure voisine, selon votre organisation réelle.

Le principal est de garder :

- le domaine dans `azurcarpark-referentiel`
- l’exposition REST ailleurs si nécessaire plus tard
- aucune logique de persistance dans le module `boot`

**Livrable** : emplacement cohérent dans l’architecture multi-modules.

---

### 7. Créer le repository Spring Data

Créer un repository dédié, par exemple :

- `ParkingSiteRepository`

Méthodes minimales recommandées :

- `Optional<ParkingSiteEntity> findByPublicId(String publicId)`
- `Optional<ParkingSiteEntity> findByCode(String code)`
- `boolean existsByCode(String code)`

Si nécessaire, ajouter plus tard :

- `findByIsActiveTrue()`
- requêtes paginées

**Livrable** : repository opérationnel.

---

### 8. Définir les opérations attendues du repository

Le backlog parle des opérations de lecture et d’écriture attendues.

Pour cette tâche, cela signifie au minimum :

- sauvegarde d’un site ;
- lecture par identifiant public ;
- lecture par code ;
- test d’existence par code.

Pas besoin à ce stade de mettre en place toute une API métier complète.

**Livrable** : périmètre minimal du repository défini.

---

### 9. Prendre en compte la règle de suppression physique

Le backlog précise :

- la suppression physique n’est pas autorisée une fois le site référencé.

Dans P1.008, cela ne signifie pas forcément qu’il faut coder la suppression logique complète tout de suite.

En revanche, il faut :

- éviter d’introduire des usages de suppression physique non contrôlée ;
- préparer la gestion par `is_active` ou futur statut ;
- documenter la règle.

Si aucune suppression n’est exposée à ce stade, la règle peut être couverte par conception.

**Livrable** : règle prise en compte dans la conception.

---

### 10. Écrire les tests de persistance

Prévoir des tests repository minimum.

Tests recommandés :

- création d’un site de parking ;
- lecture par `code` ;
- lecture par `publicId` ;
- refus du doublon de code ;
- bon renseignement des champs d’audit si déjà actifs.

Selon votre stratégie actuelle, ces tests peuvent être :

- tests d’intégration JPA ;
- tests avec base MySQL conteneurisée ;
- ou tests avec la stratégie que vous utilisez déjà autour de Flyway et MySQL.

**Livrable** : tests automatiques de persistance.

---

### 11. Vérifier l’exécution complète Flyway + JPA

La validation finale doit couvrir :

1. exécution de la migration Flyway ;
2. création réelle de la table ;
3. chargement de l’entité JPA ;
4. fonctionnement du repository.

Commande type :

```bash
./mvnw -pl azurcarpark-boot flyway:migrate
```

Puis exécution des tests concernés.

**Livrable** : chaîne de validation complète.

---

### 12. Documenter le modèle minimal

Créer une documentation courte indiquant :

- nom de la table ;
- rôle métier du site de parking ;
- règles d’unicité ;
- convention de suppression ;
- repository exposé.

Cette documentation peut être placée dans :

- `docs/`
- ou dans une note de module référentiel

**Livrable** : documentation concise du modèle.

---

## Ordre conseillé de réalisation

1. Stabiliser le modèle SQL
2. Créer la migration Flyway
3. Poser les contraintes d’unicité
4. Intégrer les champs d’audit
5. Créer `ParkingSiteEntity`
6. Créer `ParkingSiteRepository`
7. Écrire les tests repository
8. Exécuter Flyway et valider MySQL
9. Documenter

---

## Structure Java suggérée

```text
azurcarpark-referentiel
└── src/main/java/com/azurcarpark/demo/referentiel/
    ├── domain/
    │   └── ParkingSiteEntity.java
    └── repository/
        └── ParkingSiteRepository.java
```

Et côté migration :

```text
azurcarpark-boot
└── src/main/resources/db/migration/
    └── Vx__create_table_parking_site.sql
```

---

## Définition de terminé

La tâche P1.008 est terminée si :

- la table `parking_site` existe en base ;
- la migration Flyway passe sans erreur ;
- le code du site est unique en base ;
- l’entité JPA est mappée correctement ;
- le repository fonctionne pour les lectures et écritures attendues ;
- les tests principaux passent ;
- la règle de non-suppression physique est prise en compte dans la conception.

---

## Recommandations de mise en œuvre

- rester simple ;
- ne pas exposer encore d’endpoint REST si ce n’est pas demandé par la tâche ;
- garder la cohérence entre SQL, JPA et conventions d’audit ;
- ne pas introduire de logique métier lourde dans le repository ;
- garder le `publicId` comme identifiant externe futur.

---

## Prochaine étape logique après P1.008

Une fois P1.008 terminé, la suite naturelle pourra être :

- création du service applicatif autour du site de parking ;
- exposition REST du site de parking ;
- rattachement du site à d’autres éléments du référentiel ;
- gestion d’activation / désactivation métier.
