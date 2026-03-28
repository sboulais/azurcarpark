# Documentation P1.002 — Configuration MySQL et migrations Flyway

## 1. Objet

Cette documentation formalise la solution retenue pour la tâche **P1.002** du projet **azurcarpark**.

La tâche consiste à configurer la connexion MySQL pour les profils d’exécution, à mettre en place une gestion maîtrisée du schéma de base de données, et à documenter le mode opératoire de développement local.

## 2. Décision d’architecture retenue

La solution retenue est la suivante :

- utilisation de **MySQL** comme base de données relationnelle ;
- utilisation de **Flyway via Maven** pour exécuter les migrations de schéma ;
- **pas d’exécution automatique Flyway au démarrage Spring Boot** ;
- **pas d’utilisation de `schema.sql`** en parallèle ;
- utilisation d’**Hibernate uniquement en validation** du schéma lorsque les entités JPA seront présentes.

Cette approche a été retenue car elle est plus simple à diagnostiquer dans le contexte de la démonstration et permet de maîtriser explicitement les migrations.

## 3. Principe de fonctionnement

Le cycle d’exécution standard en environnement de développement est le suivant :

1. démarrer la base MySQL ;
2. exécuter les migrations Flyway via Maven ;
3. démarrer l’application Spring Boot avec le profil `dev`.

## 4. Commandes officielles

### 4.1 Migration du schéma

Depuis la racine du projet :

```bash
./mvnw -pl azurcarpark-boot flyway:migrate
```

### 4.2 Démarrage de l’application en développement

```bash
./mvnw -pl azurcarpark-boot spring-boot:run -Dspring-boot.run.profiles=dev
```

### 4.3 Vérification de l’état des migrations

```bash
./mvnw -pl azurcarpark-boot flyway:info
```

### 4.4 Validation des migrations

```bash
./mvnw -pl azurcarpark-boot flyway:validate
```

## 5. Emplacement des scripts Flyway

Les scripts SQL de migration doivent être placés dans le répertoire suivant :

```text
azurcarpark-boot/src/main/resources/db/migration
```

## 6. Convention de nommage des scripts

Les scripts doivent respecter la convention Flyway standard :

```text
V<version>__<description>.sql
```

Exemples :

```text
V1__create_table_parking.sql
V2__add_unique_index_on_parking_code.sql
V3__create_table_parking_site.sql
```

Règles à respecter :

- la version doit être strictement croissante ;
- la description doit être explicite et stable ;
- un script déjà exécuté ne doit pas être modifié ;
- toute évolution du schéma doit passer par une nouvelle migration.

## 7. Configuration applicative

Le profil `dev` doit contenir la configuration de connexion à MySQL.

Exemple de principes attendus :

- datasource MySQL locale ;
- paramètres externalisés autant que possible ;
- profil `dev` distinct du profil `test` ;
- `ddl-auto=validate` dès que les entités JPA sont en place.

## 8. Règles de configuration à respecter

Les règles suivantes s’appliquent désormais au projet :

- la structure de base est gérée par **Flyway** ;
- Hibernate ne doit pas créer ni modifier le schéma automatiquement ;
- `ddl-auto=update` et `ddl-auto=create` sont interdits en environnement normal ;
- `schema.sql` ne doit pas être utilisé en parallèle de Flyway ;
- les migrations doivent être versionnées dans Git avec le code source.

## 9. Table initiale créée

Dans le cadre de P1.002, une première table métier a été créée :

- `parking`

Cette table constitue la base du domaine de référentiel parking pour la suite du projet.

## 10. Critères de fin de tâche P1.002

La tâche P1.002 est considérée comme terminée lorsque les conditions suivantes sont remplies :

- la connexion MySQL fonctionne en profil `dev` ;
- les migrations Flyway s’exécutent via Maven ;
- la table `parking` est créée par migration ;
- l’application démarre après migration ;
- la configuration est externalisée et distincte selon les profils ;
- aucune génération implicite du schéma n’est utilisée.

## 11. Bonnes pratiques pour la suite

Pour les tâches suivantes, il est recommandé de :

- créer les entités JPA en cohérence stricte avec les migrations SQL ;
- utiliser `ddl-auto=validate` pour détecter les divergences entre le modèle JPA et le schéma ;
- ajouter une migration à chaque évolution de table, colonne, contrainte ou index ;
- conserver Flyway comme mécanisme unique de gestion du schéma.

## 12. Étapes suivantes recommandées

Les prochaines étapes logiques après P1.002 sont :

1. créer l’entité `ParkingEntity` ;
2. créer le repository `ParkingRepository` ;
3. mettre en place un premier test d’intégration de persistance ;
4. poursuivre la modélisation du domaine référentiel.
