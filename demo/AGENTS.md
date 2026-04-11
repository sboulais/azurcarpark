# AGENTS.md — AzurCarPark

Application de gestion des parkings de la métropole de Nice (Java 21 + Spring Boot 4.0.4).

---

## Architecture

Projet Maven **multi-modules** avec un POM parent (`azurcarpark-parent`). Les modules métier sont des librairies JAR assemblées par `azurcarpark-boot` qui contient le seul point d'entrée Spring Boot (`DemoApplication`).

| Module | Rôle |
|---|---|
| `azurcarpark-common` | Types et utilitaires partagés (ex. gestion d'erreurs dans `error/exception/`) |
| `azurcarpark-securite` | Sécurité applicative transverse |
| `azurcarpark-referentiel` | Données de référence (parkings, etc.) |
| `azurcarpark-abonnements` | Abonnés et contrats d'abonnement |
| `azurcarpark-reservations` | Réservations de stationnement |
| `azurcarpark-finance` | Facturation et flux financiers |
| `azurcarpark-integration` | Intégrations externes — services **SOAP** partenaires |
| `azurcarpark-boot` | Assembly Spring Boot : dépend de tous les modules, produit le JAR exécutable |

> **Règle de dépendance** : seul `azurcarpark-boot` dépend des autres modules. Les modules métier ne se dépendent pas entre eux (sauf via `azurcarpark-common`).

> **Référentiel** : `azurcarpark-referentiel` (P1.006 + P1.008 + P1.009) :
> ```text
> com.azurcarpark.demo.referentiel
> ├── controller/  ParkingController      — CRUD REST /api/v1/parkings
> │               ParkingSiteController  — REST /api/v1/parking-sites (P1.009)
> ├── model/       Parking            — entité JPA extends AuditableEntity
> │               ParkingSite        — entité JPA site de parking extends AuditableEntity (P1.008)
> │               dto/
> │                   CreateParkingRequest      — record @Valid
> │                   UpdateParkingRequest      — record @Valid
> │                   ParkingResponse           — record immuable (inclut les champs d'audit)
> │                   CreateParkingSiteRequest  — record @Valid (P1.009)
> │                   ParkingSiteResponse       — record immuable (inclut les champs d'audit) (P1.009)
> ├── repository/  ParkingRepository      — JpaRepository<Parking, Long>
> │               ParkingSiteRepository  — JpaRepository<ParkingSite, Long> (P1.008)
> └── service/     ParkingService      — logique métier + audit
>                  ParkingMapper       — conversion Parking → ParkingResponse (package-private)
>                  ParkingSiteService  — logique métier sites : create, findByPublicId, deactivate (P1.009)
>                  ParkingSiteMapper   — conversion ParkingSite → ParkingSiteResponse (package-private) (P1.009)
> ```
> **Modèle POM pour les nouveaux modules métier** (ex. `azurcarpark-abonnements`) : ajouter au minimum `azurcarpark-common` et les starters JPA si des entités sont créées :
> ```xml
> <dependency>
>     <groupId>com.azurcarpark</groupId>
>     <artifactId>azurcarpark-common</artifactId>
>     <version>${project.version}</version>
> </dependency>
> <!-- Si entités JPA -->
> <dependency>
>     <groupId>org.springframework.boot</groupId>
>     <artifactId>spring-boot-starter-data-jpa</artifactId>
> </dependency>
> ```
> **Dépendances de test supplémentaires** pour les modules avec MockMvc standalone + `@Valid` + `SecurityContextHolder` (voir `azurcarpark-referentiel/pom.xml`) :
> ```xml
> <!-- LocalValidatorFactoryBean pour @Valid dans les tests de contrôleur standalone -->
> <dependency>
>     <groupId>org.springframework.boot</groupId>
>     <artifactId>spring-boot-starter-validation</artifactId>
>     <scope>test</scope>
> </dependency>
> <!-- SecurityContextHolder dans les tests de service -->
> <dependency>
>     <groupId>org.springframework.security</groupId>
>     <artifactId>spring-security-test</artifactId>
>     <scope>test</scope>
> </dependency>
> <!-- Servlet API pour MockMvc standalone -->
> <dependency>
>     <groupId>jakarta.servlet</groupId>
>     <artifactId>jakarta.servlet-api</artifactId>
>     <scope>test</scope>
> </dependency>
> ```
> Le répertoire `src/test/java` de `azurcarpark-referentiel` contient `ParkingControllerTest`, `ParkingServiceTest`, `ParkingSiteTest`, `ParkingSiteRepositoryTest`, `ParkingSiteControllerTest` et `ParkingSiteServiceTest`, organisés par couche (`controller/`, `service/`, `repository/`, `model/`) (voir patterns dans les sections [Référentiel — CRUD Parking (P1.006)](#référentiel--crud-parking-p1006), [Référentiel — Site de parking (P1.008)](#référentiel--site-de-parking-p1008) et [Référentiel — Cas d'usage site de parking (P1.009)](#référentiel--cas-dusage-site-de-parking-p1009)).

> Les autres modules métier (`azurcarpark-abonnements`, etc.) ne contiennent pas encore de sources Java.

---

## Commandes essentielles

```powershell
# Build complet (tous les modules)
./mvnw clean install

# Build sans les tests
./mvnw clean install -DskipTests

# Build sans les tests d'intégration Testcontainers (sans Docker — utilisé dans CodeBuild)
./mvnw clean install -DskipITs

# Lancer l'application (profil dev)
./mvnw spring-boot:run -pl azurcarpark-boot -Dspring-boot.run.profiles=dev

# Lancer les tests d'intégration (Testcontainers — nécessite Docker)
./mvnw verify -pl azurcarpark-boot

# Appliquer les migrations Flyway manuellement vers la base locale
./mvnw flyway:migrate -pl azurcarpark-boot
```

> **`mvnw` sous Windows** : le fichier `mvnw` committé depuis Windows perd son bit exécutable. Corriger une fois en local : `git update-index --chmod=+x mvnw`. CodeBuild exécute `chmod +x mvnw` automatiquement.

---

## Infrastructure & déploiement

### Docker

- `Dockerfile` : image runtime **single-stage** `eclipse-temurin:21-jre-alpine`. Le JAR est produit par CodeBuild (`./mvnw clean package -DskipITs`) puis copié avec `COPY azurcarpark-boot/target/azurcarpark-boot-*.jar app.jar`. Pas de recompilation Maven dans Docker.
- Utilisateur non-root `azurcarpark` (groupe homonyme) — à ne pas supprimer.
- Port exposé : `8080`. Profil Spring injecté via `SPRING_PROFILES_ACTIVE`.

### docker-compose — pattern de superposition

`docker-compose.yml` est la **base commune** — ne jamais l'utiliser seul. Toujours superposer avec un fichier override :

| Commande | Environnement |
|---|---|
| `docker-compose -f docker-compose.yml -f docker-compose.integration.yml up -d` | intégration |
| `docker-compose -f docker-compose.yml -f docker-compose.prod.yml up -d` | production |

Variables exportées par les scripts avant `docker-compose` : `ECR_REGISTRY`, `IMAGE_TAG`, `DB_PASSWORD`, `SPRING_PROFILES_ACTIVE`, `DATA_DIR`.

- **intégration** : image taguée `develop`, données MySQL dans `/data/mysql/integration`.
- **production** : image taguée `latest`, données MySQL dans `/data/mysql/prod`, limites mémoire (`app` 768 Mo, `db` 512 Mo — dimensionné pour EC2 t3.small 2 Go RAM).
- MySQL en conteneur : image `mysql:9.4`, données sur bind-mount EBS (survivent à `docker-compose down`).
- **Conteneur `flyway`** (`flyway/flyway`) : exécute les migrations SQL **avant** le démarrage de l'application. Monte `./azurcarpark-boot/src/main/resources/db/migration` → `/flyway/sql`. `restart: "no"` — s'arrête après la migration.
- L'application attend que MySQL soit `healthy` **et** que Flyway ait terminé avec succès (`depends_on: db: condition: service_healthy` + `flyway: condition: service_completed_successfully`).
- **Flyway désactivé dans l'application** en profils `integration` et `prod` (`spring.flyway.enabled: false`) — les migrations sont exclusivement pilotées par le conteneur Docker. Seul le profil `dev` (et `flyway:migrate`) active Flyway dans l'application.

### Pipeline CI/CD (CodeBuild + CodeDeploy)

**`buildspec.yml`** — exécuté par AWS CodeBuild :
1. Runtime : Java 21 Corretto.
2. `pre_build` : `cd demo` (le dépôt n'a pas `demo/` à sa racine), connexion ECR (`aws ecr get-login-password`), calcul `ECR_REGISTRY` et `COMMIT_HASH` (7 premiers caractères du commit).
3. `build` : `./mvnw clean package -DskipITs -B --no-transfer-progress` puis `docker build` + double tag (`IMAGE_TAG` + `COMMIT_HASH`).
4. `post_build` : `docker push` des deux tags (reconstruit `ECR_REGISTRY` et `COMMIT_HASH` car `post_build` peut démarrer dans un nouveau shell).
5. `artifacts` : transmet à CodeDeploy via S3 — `appspec.yml`, les fichiers `docker-compose*.yml`, `scripts/**/*` et **`azurcarpark-boot/src/main/resources/db/migration/**`** (scripts SQL montés par le conteneur Flyway). `base-directory: demo`, `discard-paths: no`.

> Les tests Testcontainers (`*IntegrationTest`) sont **exclus** (`-DskipITs`) car Docker-in-Docker n'est pas disponible dans CodeBuild standard. Les exécuter localement via `./mvnw verify -pl azurcarpark-boot`.

Variables CodeBuild requises : `AWS_ACCOUNT_ID` (ex. `123456789012`) et `IMAGE_TAG` (`develop` pour intégration, `latest` pour production). `AWS_DEFAULT_REGION` est automatiquement disponible.

Rapports Surefire publiés dans CodeBuild : `demo/**/surefire-reports/TEST-*.xml`.

**`appspec.yml`** — exécuté par AWS CodeDeploy sur EC2 :
- Copie les fichiers de l'artefact S3 vers `/home/ec2-user/azurcarpark`.
- `permissions` : rend les fichiers `*.sh` du répertoire `scripts/` exécutables (mode 755, owner `root`) après la copie.
- Hook `ApplicationStop` → `scripts/stop_server.sh` (arrêt gracieux `azurcarpark-app` puis `azurcarpark-db`).
- Hook `ApplicationStart` → `scripts/start_app.sh` (détecte l'environnement et délègue).
- Hook `ValidateService` → `scripts/validate_service.sh` (poll `GET /actuator/health` — max 12 × 10s ; exit ≠ 0 → rollback CodeDeploy).

### Scripts de déploiement (`scripts/`)

| Script | Rôle |
|---|---|
| `start_app.sh` | Lit le tag EC2 `ENV` via IMDSv2 (fallback API EC2) → délègue à `start_integration.sh` ou `start_prod.sh` |
| `start_integration.sh` | SSM `/azurcarpark/integration/db_password` → `aws sts get-caller-identity` (calcul `ACCOUNT_ID`) → connexion ECR → `docker-compose pull` → `IMAGE_TAG=develop` → `docker-compose` integration |
| `start_prod.sh` | SSM `/azurcarpark/prod/db_password` → `aws sts get-caller-identity` (calcul `ACCOUNT_ID`) → connexion ECR → `docker-compose pull` → `IMAGE_TAG=latest` → `docker-compose` prod |
| `stop_server.sh` | `docker stop/rm azurcarpark-app` → `docker rm azurcarpark-flyway` (déjà arrêté, encore présent) → `docker stop/rm azurcarpark-db` → `docker network rm azurcarpark-net` |
| `validate_service.sh` | Poll `http://localhost:8080/actuator/health` ; échec = rollback CodeDeploy |

Permissions IAM requises sur l'EC2InstanceRole :
- `ssm:GetParameter` sur `/azurcarpark/integration/*` et `/azurcarpark/prod/*`
- `ecr:GetAuthorizationToken` + `ecr:BatchGetImage` + `ecr:GetDownloadUrlForLayer`
- `sts:GetCallerIdentity` — requis par `start_integration.sh` et `start_prod.sh` pour calculer `ACCOUNT_ID` via `aws sts get-caller-identity`
- `ec2:DescribeTags` — requis par `start_app.sh` pour le fallback de lecture du tag `ENV` quand les tags metadata IMDSv2 ne sont pas activés
- Option `Allow instance metadata tags` activée sur l'instance EC2 (pour `start_app.sh` — tag `ENV`).

---

## Base de données

- **MySQL** en production/dev, géré exclusivement par **Flyway**.
- `spring.jpa.hibernate.ddl-auto: validate` — Hibernate ne crée jamais le schéma.
- Scripts de migration : `azurcarpark-boot/src/main/resources/db/migration/` — convention `Vn__Description.sql`.
- Config locale (profil `dev`) : `localhost:3306`, user/password = `azurcarpark`.

### Conventions de schéma (voir `V1__Create_parking_table.sql`)
- Clé primaire technique : `id BIGINT AUTO_INCREMENT` (usage interne uniquement).
- Identifiant externe : `public_id CHAR(36)` (UUID) — exposé dans les APIs.
- Verrouillage optimiste : colonne `version BIGINT DEFAULT 0`.
- Horodatage automatique : `created_at` / `updated_at TIMESTAMP`.
- Activation logique : `is_active BOOLEAN NOT NULL DEFAULT TRUE`.
- Par défaut : `country_code = 'FR'`, `timezone = 'Europe/Paris'`.
- Nommage des contraintes : `pk_<table>` (clé primaire), `uk_<table>_<champ>` (unicité).

---

## Tests d'intégration

Le seul test existant (`MySqlContainerIntegrationTest`) sert de modèle de référence :

```java
@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
public class MySqlContainerIntegrationTest {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:5.7.34")
            .withDatabaseName("azurcarpark")
            .withUsername("azurcarpark")
            .withPassword("azurcarpark")
            .withInitScript("db/testcontainers/init.sql");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    ApplicationContext context;

    @Test
    void contextLoads() {
        assertNotNull(context);
    }
}
```

- Profil `test` désactive Flyway et désactive `show-sql` — le schéma est créé par `withInitScript`.
- Script d'initialisation : `azurcarpark-boot/src/test/resources/db/testcontainers/init.sql` — consolide toutes les migrations actives (V1 + V2 + V3) en une seule passe exécutée au démarrage du conteneur, **avant** que Spring Boot ne s'y connecte.
- **Règle de maintenance** : à chaque nouvelle migration Flyway (ex. `V4__...sql`), répercuter les changements DDL dans `init.sql`.
- Docker est requis pour faire tourner les tests Testcontainers.
- **Convention de nommage** : les tests Testcontainers doivent avoir le suffixe `IntegrationTest` (ex. `MySqlContainerIntegrationTest`). `maven-surefire-plugin` les **exclut** ; `maven-failsafe-plugin` les **cible** via `./mvnw verify`. Ne jamais utiliser `@SpringBootTest` sans Testcontainers dans les modules métier.
- **Dépendances Testcontainers** : Spring Boot 4.x impose Testcontainers **2.x** via son BOM (`testcontainers.version=2.0.4`). Les noms de modules ont changé — utiliser le préfixe `testcontainers-` ; les versions sont gérées par le BOM, ne pas les déclarer explicitement :
  ```xml
  <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>testcontainers-mysql</artifactId>        <!-- et non mysql -->
      <scope>test</scope>
  </dependency>
  <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>testcontainers-junit-jupiter</artifactId> <!-- et non junit-jupiter -->
      <scope>test</scope>
  </dependency>
  ```
  Les classes (`MySQLContainer`, `@Testcontainers`, `@Container`) conservent les mêmes packages qu'en 1.x.

### Tests unitaires (modules métier)

`GlobalExceptionHandlerTest` (`azurcarpark-common`) illustre le modèle à suivre dans les modules métier : MockMvc en mode **standalone** (sans contexte Spring Boot, sans base de données, sans `@SpringBootTest`).

```java
@BeforeEach
void setUp() {
    mockMvc = MockMvcBuilders
            .standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .setValidator(validator)
            .build();
}
```

`azurcarpark-common` contient également des tests unitaires sans MockMvc ni contexte Spring illustrant d'autres patterns :
- `AuditorAwareImplTest` — manipulation directe du `SecurityContextHolder` (pas d'extension Mockito)
- `CorrelationIdFilterTest` — `MockHttpServletRequest` / `MockHttpServletResponse` / `MockFilterChain`
- `RestRequestLoggingFilterTest` — même pattern que `CorrelationIdFilterTest` + simulation du `SecurityContextHolder` pour résolution de l'utilisateur ; instanciation directe sans contexte Spring
- `AuditServiceTest` — instanciation directe du service, vérification via `assertThatNoException`

---

## Conventions de code

- **Java 21** obligatoire — utiliser les fonctionnalités modernes (records, sealed classes, pattern matching, etc.).
- Nouveau code métier → créer le bean dans le module fonctionnel correspondant, **pas dans `azurcarpark-boot`**.
- Les classes partagées (exceptions, DTOs communs) vont dans `azurcarpark-common`.
- Le package racine est `com.azurcarpark.demo` suivi du nom du module (ex. `com.azurcarpark.demo.common`).
- Contrat REST documenté dans `docs/rest-contract.md` — conventions de routes, pagination, tri, réponses d'erreur et règles de mise en œuvre à respecter pour tout nouvel endpoint.
- Exemples concrets d'application du contrat REST par ressource dans `docs/examples/` (ex. `parking-endpoints.md`).
- Rapport Checkstyle disponible via `./mvnw site -pl azurcarpark-boot` (`maven-checkstyle-plugin:3.6.0`, configuration Sun par défaut — aucun fichier `checkstyle.xml` personnalisé, pas de gate de build).

---

## Gestion des erreurs

Toutes les réponses d'erreur API sont centralisées dans `GlobalExceptionHandler` (`@RestControllerAdvice`, `azurcarpark-common`). Ne pas lever de `RuntimeException` brute — utiliser la hiérarchie ci-dessous.

### Hiérarchie d'exceptions (`sealed class`)

`AzurCarParkException` est une `sealed class` ; ses quatre sous-types directs sont :

| Exception | HTTP | Usage |
|---|---|---|
| `ResourceNotFoundException` | 404 | Ressource introuvable |
| `BusinessConflictException` | 409 | Conflit métier |
| `FunctionalValidationException` | 400 | Validation fonctionnelle explicite (hors `@Valid`) |
| `TechnicalException` | 500 | Erreur technique — le message interne n'est **jamais** exposé au client |

```java
// Exemples d'usage
throw new ResourceNotFoundException(ErrorCode.PARKING_NOT_FOUND, "Parking introuvable.");
throw new BusinessConflictException(ErrorCode.PARKING_CODE_ALREADY_EXISTS, "Un parking avec ce code existe déjà.");
// TechnicalException accepte un Throwable cause pour wrapper les exceptions techniques
throw new TechnicalException(ErrorCode.INTERNAL_ERROR, "Erreur lors de l'appel externe.", cause);
```

### Handlers supplémentaires dans `GlobalExceptionHandler`

Au-delà des 4 exceptions métier, le handler centralise également :

| Exception capturée | HTTP | Déclencheur |
|---|---|---|
| `MethodArgumentNotValidException` | 400 | `@Valid` sur un `@RequestBody` |
| `ConstraintViolationException` | 400 | `@Validated` sur `@RequestParam` / `@PathVariable` |
| `AccessDeniedException` | 403 | Accès refusé par Spring Security |
| `Exception` (fallback) | 500 | Toute erreur inattendue |

### Contrat JSON — `ApiErrorResponse`

Record immuable (`azurcarpark-common/…/error/ApiErrorResponse.java`) renvoyé pour toutes les erreurs :
`timestamp`, `status`, `error`, `code` (`ErrorCode`), `message`, `path`, `details` (liste de `ApiFieldError` pour les erreurs `@Valid`).

Deux factory methods :
- `ApiErrorResponse.of(status, error, code, message, path)` — sans détails de champs.
- `ApiErrorResponse.withDetails(status, error, code, message, path, List<ApiFieldError>)` — avec détails (chaque `ApiFieldError` porte `field`, `rejectedValue`, `message`).

> **Sérialisation JSON** : tout contexte manipulant `ApiErrorResponse` doit configurer l'`ObjectMapper` avec `JavaTimeModule` et `WRITE_DATES_AS_TIMESTAMPS=false` pour que le champ `timestamp` (`Instant`) soit sérialisé en ISO-8601. Voir `SecurityConfigTest.MinimalWebConfig` pour le modèle de bean.

> **Bean `ObjectMapper` obligatoire** : Spring Boot 4.x embarque Jackson 3.x (`tools.jackson.core`), mais `azurcarpark-common` et `azurcarpark-securite` utilisent Jackson 2.x (`com.fasterxml.jackson.core`). Spring Boot ne fournit **pas** automatiquement un bean `com.fasterxml.jackson.databind.ObjectMapper`. Ce bean est déclaré explicitement dans `azurcarpark-boot/…/config/JacksonConfig.java` — **ne pas le supprimer**, l'application ne démarre plus sans lui.

### Ajouter un code d'erreur

Ajouter une constante dans l'enum `ErrorCode` (`azurcarpark-common/…/error/ErrorCode.java`), dans la catégorie correspondante (Validation / Conflits métier / Ressources absentes / Sécurité / Technique).

---

## Points d'intégration externes

- `azurcarpark-integration` : clients **SOAP** vers des partenaires externes. Tout appel sortant passe par ce module.
- `SoapExchangeLogger` (`azurcarpark-integration/…/log/`) : service de journalisation des échanges SOAP — à appeler après chaque appel partenaire.
- `SoapExchange` : record immuable portant les champs `partner`, `operationType`, `direction` (`IN`/`OUT`), `statusCode`, `durationMs`, `correlationId`, `result` (`SUCCESS`/`FAILURE`), `errorMessage`.
- `SoapExchangeLoggerTest` (`azurcarpark-integration`) : tests unitaires sans contexte Spring — instanciation directe, vérification via `assertThatNoException`, utilise `CorrelationIdHolder.set()`/`clear()` dans `@AfterEach`.
- Flyway Maven plugin configuré dans `azurcarpark-boot/pom.xml` pour les migrations manuelles vers une base locale.

## Référentiel — CRUD Parking (P1.006)

Module `azurcarpark-referentiel` — première feature métier, connecte toutes les couches P1.003–005.

### Endpoints REST

| Méthode   | Chemin                        | Rôles autorisés              | Réponse                          |
|-----------|-------------------------------|------------------------------|----------------------------------|
| `POST`    | `/api/v1/parkings`            | `MANAGER`, `ADMIN`           | `201 Created` + `ParkingResponse` + `Location` |
| `GET`     | `/api/v1/parkings`            | `READONLY`, `MANAGER`, `ADMIN` | `200 OK` + `Page<ParkingResponse>` — `@PageableDefault(size = 20, sort = "code")` |
| `GET`     | `/api/v1/parkings/{publicId}` | `READONLY`, `MANAGER`, `ADMIN` | `200 OK` + `ParkingResponse`     |
| `PUT`     | `/api/v1/parkings/{publicId}` | `MANAGER`, `ADMIN`           | `200 OK` + `ParkingResponse`     |
| `DELETE`  | `/api/v1/parkings/{publicId}` | `ADMIN`                      | `204 No Content` (désactivation logique) |

> `DELETE` est une **désactivation logique** (`is_active = false`), pas une suppression physique. Opération irréversible via l'API publique.

### Règles métier

- `code` doit être unique (contrôle via `existsByCode` à la création, `existsByCodeAndPublicIdNot` à la mise à jour).
- `countryCode` et `timezone` sont optionnels dans les requêtes — le service applique les valeurs par défaut `"FR"` / `"Europe/Paris"` si absents ou vides.
- `isActive` n'est pas modifiable via `PUT` — passe seulement par `DELETE`.
- Le `publicId` (UUID v4) est généré par le service à la création ; jamais fourni par le client.
- `Parking` utilise une **factory method statique** `Parking.create(publicId, code, name, description, addressLine1, addressLine2, postalCode, city, countryCode, timezone)` — le constructeur par défaut est `protected` (réservé à JPA). Utilisée dans le service et dans les tests via `buildSavedParking`.

### Migrations Flyway

- `V1__Create_parking_table.sql` — table `parking` initiale (sans colonnes d'audit utilisateur).
- `V2__Add_audit_columns_parking.sql` — ajoute `created_by` et `updated_by` (prérequis `extends AuditableEntity`).

### Pattern — test unitaire de contrôleur

`ParkingControllerTest` illustre le modèle pour les contrôleurs REST de modules métier :

```java
// Standalone MockMvc avec PageableHandlerMethodArgumentResolver et ObjectMapper configuré
mockMvc = MockMvcBuilders
        .standaloneSetup(new ParkingController(parkingService))
        .setControllerAdvice(new GlobalExceptionHandler())
        .setValidator(validator)
        .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
        .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
        .build();
```

> **`Page<T>` en test** : toujours utiliser `new PageImpl<>(list, PageRequest.of(0, 20), total)` — `new PageImpl<>(list)` utilise `Unpaged` dont `getOffset()` lève `UnsupportedOperationException` lors de la sérialisation Jackson.

### Pattern — test unitaire de service

`ParkingServiceTest` illustre le modèle pour les services métier avec audit et contexte de sécurité :

```java
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)  // stubs SecurityContext non utilisés en lecture
class ParkingServiceTest {
    @BeforeEach void setUp() {
        // Simuler un utilisateur authentifié pour resolveCurrentUser()
        var mockAuth = mock(Authentication.class);
        when(mockAuth.getName()).thenReturn("manager");
        when(mockAuth.isAuthenticated()).thenReturn(true);
        when(mockAuth.getPrincipal()).thenReturn("manager");
        var ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(mockAuth);
        SecurityContextHolder.setContext(ctx);
    }
    @AfterEach void tearDown() { SecurityContextHolder.clearContext(); }
}
```

> L'id technique de l'entité `Parking` n'a pas de setter public (géré par JPA). En test, le définir par réflexion : `Field f = Parking.class.getDeclaredField("id"); f.setAccessible(true); f.set(parking, 1L);`

---

## Sécurité (P1.004)

Socle de sécurité dans `azurcarpark-securite`, assemblé automatiquement via le scan Spring Boot (`com.azurcarpark.demo.securite.*`).

### Stratégie
- **Spring Security 7** + **HTTP Basic** stateless (pas de session, CSRF désactivé).
- Utilisateurs de démonstration en mémoire (`DemoUserDetailsService`).
- Erreurs `401`/`403` conformes au contrat JSON `ApiErrorResponse` (P1.003).

### Structure du module `azurcarpark-securite`

```text
com.azurcarpark.demo.securite
├── config/   SecurityConfig          — SecurityFilterChain, règles d'autorisation
├── auth/     SecurityUsersConfig     — @Bean PasswordEncoder (BCrypt)
│             DemoUserDetailsService  — utilisateurs en mémoire
├── handler/  RestAuthenticationEntryPoint — réponse 401 (format ApiErrorResponse)
│             RestAccessDeniedHandler       — réponse 403 (format ApiErrorResponse)
└── model/    SecurityRole            — enum READONLY / MANAGER / ADMIN
```

`SecurityRole` expose deux méthodes utilitaires :
- `roleName()` → `"ADMIN"` — à utiliser avec `hasAnyRole(SecurityRole.ADMIN.roleName())`.
- `authority()` → `"ROLE_ADMIN"` — forme complète avec préfixe Spring Security.

### Utilisateurs de démonstration

| Identifiant | Mot de passe   | Rôle       |
|-------------|----------------|------------|
| `admin`     | `admin123`     | `ADMIN`    |
| `manager`   | `manager123`   | `MANAGER`  |
| `readonly`  | `readonly123`  | `READONLY` |

### Règles d'autorisation

| Méthode    | Chemin        | Rôles autorisés              |
|------------|---------------|------------------------------|
| `GET`      | `/api/**`     | `READONLY`, `MANAGER`, `ADMIN` |
| `POST`     | `/api/**`     | `MANAGER`, `ADMIN`            |
| `PUT`      | `/api/**`     | `MANAGER`, `ADMIN`            |
| `DELETE`   | `/api/**`     | `ADMIN`                       |
| `GET`      | `/actuator/health` | public (sans auth)       |
| `*`        | `/**` (autres) | tout utilisateur authentifié |

### Tests de sécurité (`SecurityConfigTest`)

Contexte minimal `@ExtendWith(SpringExtension.class)` + `@WebAppConfiguration` + `@ContextConfiguration` — sans `@SpringBootApplication`, sans base de données.

- **`httpBasic(user, pwd)`** → teste l'authentification réelle (credentials valides/invalides).
- **`@WithMockUser(roles = "...")`** → teste les règles d'autorisation (contexte pré-injecté, fiable en Spring Security 7).

---

## Audit (P1.005)

Socle d'audit dans `azurcarpark-common`, assemblé automatiquement via le scan Spring Boot (`com.azurcarpark.demo.common.audit.*`).

### Objectif
- Tracer les opérations métier sensibles (création, modification de statut, émission financière, rejeu de flux).
- Alimenter automatiquement les champs d'audit sur les entités JPA critiques.
- Corréler les logs techniques et fonctionnels via un identifiant de requête.

### Structure du package `com.azurcarpark.demo.common.audit`

```text
com.azurcarpark.demo.common.audit
├── config/   JpaAuditingConfig       — @EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")
├── model/    AuditableEntity         — @MappedSuperclass : createdAt, updatedAt, createdBy, updatedBy
│             AuditEvent              — record immuable représentant un événement d'audit fonctionnel
├── service/  AuditService            — journalise les AuditEvent en log structuré
├── web/      CorrelationIdFilter     — OncePerRequestFilter : gère le X-Correlation-ID
└── support/  AuditorAwareImpl        — AuditorAware<String> : utilisateur courant ou "system"
              CorrelationIdHolder     — ThreadLocal : accès au correlationId hors contexte web
```

### Entités auditées

Toute entité critique doit étendre `AuditableEntity` et posséder les quatre colonnes SQL correspondantes (migration Flyway requise) :

| Colonne SQL    | Champ Java    | Rempli par                     |
|----------------|---------------|--------------------------------|
| `created_at`   | `createdAt`   | Spring Data JPA Auditing       |
| `updated_at`   | `updatedAt`   | Spring Data JPA Auditing       |
| `created_by`   | `createdBy`   | `AuditorAwareImpl`             |
| `updated_by`   | `updatedBy`   | `AuditorAwareImpl`             |

> **Migration Flyway** : ajouter `created_by VARCHAR(100) NOT NULL DEFAULT 'system'` et `updated_by VARCHAR(100) NOT NULL DEFAULT 'system'` à chaque table correspondante avant d'étendre `AuditableEntity`.
>
> **Migrations appliquées sur `parking`** : `V1__Create_parking_table.sql` crée la table avec `created_at`/`updated_at` ; `V2__Add_audit_columns_parking.sql` ajoute `created_by`/`updated_by` (déjà appliqué). Pour toute nouvelle table auditée, reproduire ce modèle :
> ```sql
> ALTER TABLE <table>
>     ADD COLUMN created_by VARCHAR(100) NOT NULL DEFAULT 'system',
>     ADD COLUMN updated_by VARCHAR(100) NOT NULL DEFAULT 'system';
> ```

### Audit fonctionnel — `AuditService`

Les deux factory methods (`success` / `failure`) ont la même signature à 9 paramètres :
`(eventType, domain, entityType, entityId, entityPublicId, action, performedBy, correlationId, message)`

```java
// Émettre un événement de succès (CREATE) — voir ParkingService.create()
auditService.record(AuditEvent.success(
    "ENTITY_CREATED", "REFERENTIEL", "PARKING",
    saved.getId().toString(), saved.getPublicId(),
    "CREATE", resolveCurrentUser(), CorrelationIdHolder.get(),
    "Création du parking « " + saved.getCode() + " »"));

// Émettre un événement de succès (UPDATE) — voir ParkingService.update()
auditService.record(AuditEvent.success(
    "ENTITY_UPDATED", "REFERENTIEL", "PARKING",
    saved.getId().toString(), saved.getPublicId(),
    "UPDATE", resolveCurrentUser(), CorrelationIdHolder.get(),
    "Mise à jour du parking « " + saved.getCode() + " »"));

// Émettre un événement d'échec — failure() a la même signature que success()
auditService.record(AuditEvent.failure(
    "STATUS_CHANGED", "REFERENTIEL", "PARKING",
    entityId, publicId, "DEACTIVATE", performedBy,
    CorrelationIdHolder.get(), "Désactivation échouée"));
```

Format de log produit :
```text
AUDIT_EVENT=ENTITY_CREATED domain=REFERENTIEL entityType=PARKING entityId=1
  entityPublicId=pk-uuid-123 action=CREATE user=manager
  outcome=SUCCESS correlationId=abc-123 message="Création d'un parking"

```

### Corrélation des requêtes — `CorrelationIdFilter`

- En-tête entrant/sortant : `X-Correlation-ID`
- Clé MDC : `correlationId` (disponible dans tous les appenders de logs)
- Thread-local : `CorrelationIdHolder.get()` / `set(String)` / `clear()` (accessible dans les services et les tests sans injection)
- Si l'en-tête est absent → UUID v4 généré automatiquement
- Les handlers sécurité (`RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`) lisent ce holder pour corréler les événements 401/403

### `AuditorAwareImpl` — utilisateur courant

| Contexte                          | Valeur retournée         |
|-----------------------------------|--------------------------|
| Utilisateur authentifié           | `authentication.getName()` |
| Utilisateur anonyme (`anonymousUser`) | `"system"`           |
| Aucun contexte de sécurité        | `"system"`               |

---

## Observabilité (P1.007)

Socle minimal d'exploitabilité : endpoints Actuator, logs REST structurés, logs SOAP, métriques.

### Endpoints Actuator

| Profil | Endpoints exposés | Détails health |
|--------|-------------------|----------------|
| `dev`  | `health`, `info`, `metrics` | `always` (composants visibles) |
| `integration` | `health`, `info` | `always` |
| `prod` | `health` uniquement | `never` |
| défaut (base) | `health` uniquement | `never` |

- `/actuator/health` est public (sans auth) — les autres endpoints Actuator requièrent une authentification.
- Fichiers de configuration : `application.properties` (base), `application-dev.yml`, `application-integration.yml`, `application-prod.yml`, `application-test.yml` (tous dans `azurcarpark-boot/src/main/resources/`).
- `info.app.*` renseigné dans `application-dev.yml` (nom, description, version) et `application-integration.yml` (nom, description, version, **environment**).

### Logs REST structurés — `RestRequestLoggingFilter`

Filtre `@Component` dans `azurcarpark-common/audit/web/`, exécuté après la chaîne complète (ordre `LOWEST_PRECEDENCE`).

Format de log produit :
```text
event=REST_CALL correlationId={id} method={method} path={path} status={status} durationMs={duration} user={user}
```

- Les endpoints `/actuator/**` sont exclus (`shouldNotFilter`).
- Le `correlationId` est lu depuis l'en-tête de réponse `X-Correlation-ID` (positionné par `CorrelationIdFilter`).
- L'utilisateur est résolu depuis `SecurityContextHolder` ; vaut `"anonymous"` si non authentifié.

### Logs SOAP structurés — `SoapExchangeLogger`

Service `@Service` dans `azurcarpark-integration/…/log/`, à injecter dans chaque client SOAP.

```java
// Appel réussi — niveau INFO
soapExchangeLogger.record(new SoapExchange(
    "PARTNER_A", "GetParking", SoapExchange.SoapDirection.OUT,
    "200", durationMs, CorrelationIdHolder.get(), SoapExchange.SoapResult.SUCCESS, null));

// Appel en échec — niveau WARN
soapExchangeLogger.record(new SoapExchange(
    "PARTNER_A", "GetParking", SoapExchange.SoapDirection.OUT,
    "FAULT", durationMs, CorrelationIdHolder.get(), SoapExchange.SoapResult.FAILURE, e.getMessage()));
```

Format de log produit :
```text
event=SOAP_CALL partner=PARTNER_A type=GetParking direction=OUT status=200 durationMs=42 correlationId=abc123 result=SUCCESS
event=SOAP_CALL partner=PARTNER_A type=GetParking direction=OUT status=FAULT durationMs=350 correlationId=abc123 result=FAILURE error="Service unavailable"
```

- Le `correlationId` est résolu en cascade : échange → `CorrelationIdHolder` → `"n/a"`.
- Les échanges `FAILURE` sont loggés en `WARN`, les `SUCCESS` en `INFO`.
- `azurcarpark-integration/pom.xml` dépend de `azurcarpark-common` (pour `CorrelationIdHolder`).

---

## Référentiel — Site de parking (P1.008)

Migration Flyway et modèle JPA du site de parking dans `azurcarpark-referentiel`.

### Migration Flyway

- `V3__Create_parking_site_table.sql` — table `parking_site` avec colonnes d'audit complètes (inclus `created_by`/`updated_by`).
- `azurcarpark-boot/src/test/resources/db/testcontainers/init.sql` consolidé avec V3 (règle de maintenance à respecter lors des futures migrations).

### Modèle `ParkingSite`

Entité JPA `com.azurcarpark.demo.referentiel.model.ParkingSite` extends `AuditableEntity`.

| Colonne SQL  | Champ Java | Contrainte |
|---|---|---|
| `id`         | `id`       | PK, AUTO_INCREMENT, usage interne uniquement |
| `public_id`  | `publicId` | UNIQUE, non modifiable (`updatable = false`) |
| `code`       | `code`     | UNIQUE — règle métier : unique dans tout le référentiel |
| `name`       | `name`     | libellé métier |
| `is_active`  | `active`   | désactivation logique uniquement (`setActive(false)`) |
| `version`    | `version`  | verrouillage optimiste (`@Version`) |

Factory method : `ParkingSite.create(publicId, code, name)` — constructeur `protected` réservé à JPA.

**Règle de suppression** : la suppression physique n'est pas autorisée. Désactivation exclusive via `setActive(false)`.

### Repository `ParkingSiteRepository`

`JpaRepository<ParkingSite, Long>` — méthodes déclarées :

| Méthode | Usage |
|---|---|
| `findByPublicId(String)` | lecture par UUID externe |
| `findByCode(String)` | lecture par code métier |
| `existsByCode(String)` | contrôle d'unicité à la création |
| `existsByCodeAndPublicIdNot(String, String)` | contrôle d'unicité à la mise à jour |

### Tests

- `ParkingSiteTest` — tests unitaires de la factory method et des setters (sans Spring ni base).
- `ParkingSiteRepositoryTest` — tests unitaires du contrat repository (Mockito, sans base).

---

## Référentiel — Cas d'usage site de parking (P1.009)

Service, contrôleur et tests du cas d'usage complet autour du site de parking dans `azurcarpark-referentiel`.

### Endpoints REST

| Méthode | Chemin | Rôles autorisés | Réponse |
|---------|--------|-----------------|---------|
| `POST` | `/api/v1/parking-sites` | `MANAGER`, `ADMIN` | `201 Created` + `ParkingSiteResponse` + `Location` |
| `GET` | `/api/v1/parking-sites/{publicId}` | `READONLY`, `MANAGER`, `ADMIN` | `200 OK` + `ParkingSiteResponse` |
| `POST` | `/api/v1/parking-sites/{publicId}/deactivate` | `MANAGER`, `ADMIN` | `204 No Content` (désactivation logique) |

> La désactivation est exposée via `POST /{publicId}/deactivate` (sémantique métier explicite).
> Aucun endpoint `DELETE` n'est exposé — la suppression physique est interdite.

### Règles métier

- `code` doit être unique (contrôle via `existsByCode` à la création).
- Le `publicId` (UUID v4) est généré par le service à la création ; jamais fourni par le client.
- `active` est toujours `true` à la création ; passe à `false` uniquement via `/deactivate`.
- La suppression physique n'est jamais utilisée dans le service — `delete(...)` du repository n'est pas appelé.
- `ParkingSite` utilise une **factory method statique** `ParkingSite.create(publicId, code, name)`.

### Codes d'erreur

| Code | HTTP | Déclencheur |
|------|------|-------------|
| `PARKING_SITE_CODE_ALREADY_EXISTS` | 409 | Code site déjà utilisé à la création |
| `PARKING_SITE_NOT_FOUND` | 404 | Site introuvable par `publicId` |

### Audit fonctionnel

```java
// Création — dans ParkingSiteService.create()
auditService.record(AuditEvent.success(
    "ENTITY_CREATED", "REFERENTIEL", "PARKING_SITE",
    saved.getId().toString(), saved.getPublicId(),
    "CREATE", resolveCurrentUser(), CorrelationIdHolder.get(),
    "Création du site « " + saved.getCode() + " »"));

// Désactivation — dans ParkingSiteService.deactivate()
auditService.record(AuditEvent.success(
    "STATUS_CHANGED", "REFERENTIEL", "PARKING_SITE",
    site.getId().toString(), publicId,
    "DEACTIVATE", resolveCurrentUser(), CorrelationIdHolder.get(),
    "Désactivation du site « " + site.getCode() + " »"));
```

### Pattern — test unitaire de service (ParkingSiteServiceTest)

Suit le même modèle que `ParkingServiceTest` :
- `@ExtendWith(MockitoExtension.class)` + `@MockitoSettings(strictness = Strictness.LENIENT)`.
- Contexte de sécurité simulé via `SecurityContextHolder` dans `@BeforeEach`.
- Id technique fixé par réflexion : `Field f = ParkingSite.class.getDeclaredField("id"); f.setAccessible(true); f.set(site, 1L)`.
- Vérification explicite que `delete(...)` n'est jamais appelé (`verify(repo, never()).delete(any())`).

### Pattern — test unitaire de contrôleur (ParkingSiteControllerTest)

Suit le même modèle que `ParkingControllerTest` (MockMvc standalone) sans `PageableHandlerMethodArgumentResolver` (pas de pagination sur les sites).

---

## Intégration SOAP partenaire (P2.042)

**Implémenté** dans `azurcarpark-integration`.

### Partenaire de référence

**AAM — Azur Access Maintenance** — premier prestataire pour les interventions sur les barrières. Le socle est **généraliste** : tout futur partenaire ajoute son implémentation dans `infrastructure/soap/<partenaire>/` sans modifier le contrat interne.

Opérations SOAP : `createMaintenanceRequest`, `getMaintenanceRequestStatus`.

### Structure réelle de `azurcarpark-integration`

```text
com.azurcarpark.demo.integration
├── api/
│   └── PartnerMaintenancePort.java           — seul point d'accès exposé hors du module
├── application/
│   ├── command/
│   │   └── MaintenanceRequestCommand.java    — record (parkingSiteCode, barrierCode, incidentType, severity, description, reportedAt)
│   ├── model/
│   │   ├── MaintenanceIncidentType.java      — enum interne : BARRIER_STUCK_OPEN, …, OTHER
│   │   ├── MaintenanceSeverity.java          — enum interne : LOW, MEDIUM, HIGH, CRITICAL
│   │   ├── MaintenanceRequestStatus.java     — enum interne : PENDING, …, CANCELLED
│   │   └── PartnerMaintenanceError.java      — record immuable d'erreur applicatif (découplé de PartnerMaintenanceFault) ; factory method : PartnerMaintenanceError.from(fault)
│   └── result/
│       ├── MaintenanceRequestResult.java     — record (partnerRequestId, status, estimatedResponseAt)
│       └── MaintenanceRequestStatusResult.java — record (partnerRequestId, status, updatedAt, technicianName, resolutionNotes)
├── infrastructure/
│   └── soap/
│       ├── aam/
│       │   ├── config/
│       │   │   ├── AamSoapProperties.java         — @ConfigurationProperties(prefix="integration.aam") (P2.043)
│       │   │   └── AamSoapClientConfig.java        — @Configuration : proxy CXF + timeouts + Basic Auth (P2.043)
│       │   ├── client/
│       │   │   └── AamMaintenanceAdapter.java      — @Component implements PartnerMaintenancePort (P2.043)
│       │   ├── generated/                    — classes CXF générées depuis le WSDL (target/ — ne pas modifier)
│       │   └── mapper/
│       │       ��── AamMaintenanceSoapRequestMapper.java   — @Component
│       │       └── AamMaintenanceSoapResponseMapper.java  — @Component
│       └── model/
│           └── PartnerMaintenanceFault.java  — exception checked propagée par PartnerMaintenancePort
└── log/
    ├── SoapExchange.java                     — record immuable d'un échange SOAP
    └── SoapExchangeLogger.java               — @Service de journalisation (voir P1.007)
```

WSDL versionné : `azurcarpark-integration/src/main/resources/wsdl/aam-maintenance.wsdl`

Régénérer les artefacts : `./mvnw generate-sources -pl azurcarpark-integration`

### Enums internes ↔ SOAP AAM

Les noms d'enum internes sont **identiques** aux valeurs SOAP — la conversion n'utilise pas de table de correspondance :

| Enum interne | Enum SOAP | Conversion |
|---|---|---|
| `MaintenanceIncidentType` | `IncidentType` | `IncidentType.fromValue(e.name())` |
| `MaintenanceSeverity` | `Severity` | `Severity.fromValue(e.name())` |
| `MaintenanceRequestStatus` | `MaintenanceStatus` | `MaintenanceRequestStatus.valueOf(s.name())` |

> Pour un futur partenaire dont les valeurs diffèrent, implémenter une table de correspondance explicite dans son mapper.

### Règles d'architecture

- Les classes dans `infrastructure.soap.aam.generated` ne sont **jamais exposées** hors du module — seul `api/PartnerMaintenancePort` est accessible depuis l'extérieur.
- Le métier interne (`application/`) ne dépend pas des classes générées WSDL.
- Les mappers sont **AAM-spécifiques** (`aam/mapper/`) — chaque futur partenaire a son propre sous-package `infrastructure/soap/<partenaire>/`.
- La gestion runtime (timeouts, auth, retry, circuit-breaker) est hors périmètre P2.042 → **implémentée en P2.043**.
- L'orchestration applicative et la journalisation des échanges → **P2.044**.

### Tests (34 tests, 0 échec)

| Classe de test | Couche |
|---|---|
| `AamMaintenanceSoapRequestMapperTest` | mapper requête |
| `AamMaintenanceSoapResponseMapperTest` | mapper réponse |
| `AamMaintenanceMarshallingTest` | marshalling JAXB |
| `PartnerMaintenanceFaultTest` | modèle fault |
| `PartnerMaintenanceErrorTest` | modèle erreur applicatif |
| `SoapExchangeLoggerTest` | journalisation |

### Documentation

- `docs/partner-soap-contract.md` — opérations, structures de message, types énumérés, faults.
- `docs/partner-soap-mapping.md` — logique de mapping champ par champ, conversions temporelles, procédure de régénération, ajout d'un nouveau partenaire.

---

## Intégration SOAP partenaire — Client runtime AAM (P2.043)

**Implémenté** dans `azurcarpark-integration`.

### Composants ajoutés

| Classe | Package | Rôle |
|---|---|---|
| `AamSoapProperties` | `infrastructure.soap.aam.config` | `@ConfigurationProperties(prefix="integration.aam")` — endpoint, auth, timeouts, retry |
| `AamSoapClientConfig` | `infrastructure.soap.aam.config` | `@Configuration` — crée le proxy CXF `AamMaintenancePortType` avec Basic Auth et timeouts |
| `AamMaintenanceAdapter` | `infrastructure.soap.aam.client` | `@Component implements PartnerMaintenancePort` — adaptateur runtime avec retry et logs |

### Propriétés de configuration (`integration.aam.*`)

| Propriété | Défaut | Description |
|---|---|---|
| `endpoint-url` | — | URL endpoint SOAP AAM **(obligatoire)** |
| `username` | — | Identifiant Basic Auth **(obligatoire)** |
| `password` | — | Mot de passe Basic Auth — **ne jamais logger** **(obligatoire)** |
| `connect-timeout-ms` | `5000` | Timeout TCP connexion (ms) |
| `receive-timeout-ms` | `15000` | Timeout réception réponse (ms) |
| `max-retries` | `2` | Retries supplémentaires après la 1re tentative |
| `retry-delay-ms` | `500` | Délai fixe entre tentatives (ms) |

> `AAM_PASSWORD` est injecté par Docker en profils `integration` et `prod` (même pattern que `DB_PASSWORD`).

### Stratégie de retry

- **Retryables** : faults `SERVICE_UNAVAILABLE`, `TECHNICAL_ERROR` + toute `WebServiceException`
- **Non retryables** (propagation immédiate) : `INVALID_REQUEST`, `UNKNOWN_EQUIPMENT`, `DUPLICATE_REQUEST`
- Tentatives totales = `1 + max-retries`. Délai fixe (`retry-delay-ms`) entre tentatives.
- Retries épuisés sur fault → `PartnerMaintenanceFault` ; sur erreur réseau → `TechnicalException(PARTNER_SOAP_ERROR)`

### Dépendances CXF runtime ajoutées au POM `azurcarpark-integration`

```xml
<dependency>
    <groupId>org.apache.cxf</groupId>
    <artifactId>cxf-rt-frontend-jaxws</artifactId>    <!-- JaxWsProxyFactoryBean, ClientProxy -->
    <version>${cxf.version}</version>
</dependency>
<dependency>
    <groupId>org.apache.cxf</groupId>
    <artifactId>cxf-rt-transports-http</artifactId>   <!-- HTTPConduit, HTTPClientPolicy -->
    <version>${cxf.version}</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-autoconfigure</artifactId> <!-- @ConfigurationProperties -->
</dependency>
```

### Code d'erreur ajouté dans `ErrorCode`

`PARTNER_SOAP_ERROR` — levé par `TechnicalException` quand un appel SOAP AAM échoue après épuisement des retries ou sur interruption.

### Tests (18 tests, 0 échec — P2.043)

| Classe de test | Package | Nb tests |
|---|---|---|
| `AamSoapPropertiesTest` | `config` | 3 |
| `AamSoapClientConfigTest` | `config` | 2 |
| `AamMaintenanceAdapterTest` | `client` | 13 |

`AamMaintenanceAdapterTest` suit le pattern `@ExtendWith(MockitoExtension.class)` + `@MockitoSettings(strictness = Strictness.LENIENT)`. Le délai de retry est fixé à `0 ms` dans les tests.

### Documentation

- `docs/partner-soap-client.md` — architecture, propriétés, authentification, timeouts, retry, gestion des faults, tests, limites V1.

---

## Déclaration d'incident et transmission partenaire (P2.054)

**Implémenté** dans `azurcarpark-integration`.

### Objectif

Premier cas d'usage métier complet : déclarer un incident d'équipement via REST, persister localement, affecter un prestataire et transmettre via `PartnerMaintenancePort`.

### Endpoint REST

| Méthode | Chemin | Rôles | Réponse |
|---|---|---|---|
| `POST` | `/api/v1/maintenance-incidents` | `MANAGER`, `ADMIN` | `201 Created` + `MaintenanceIncidentResponse` + `Location` |

> **Règle de traçabilité** : un échec de transmission SOAP retourne toujours `201 Created` avec `partnerSyncStatus = FAILED` — l'incident est conservé pour rejeu (P2.045).

### Structure ajoutée dans `azurcarpark-integration`

```text
com.azurcarpark.demo.integration
├── service/
│   ├── PartnerAssignmentPolicy          — interface : assignPartner(siteCode, equipmentCode) → partnerCode
│   ├── DefaultPartnerAssignmentPolicy   — @Component : retourne "AAM" (extensible par @Primary)
│   ├── MaintenanceIncidentDeclarationService — @Service @Transactional : orchestration complète
│   └── MaintenanceIncidentMapper        — (package-private) : MaintenanceIncident → MaintenanceIncidentResponse
└── web/
    ├── MaintenanceIncidentController    — @RestController POST /api/v1/maintenance-incidents
    └── dto/
        ├── DeclareMaintenanceIncidentRequest  — record @Valid (P2.054)
        └── MaintenanceIncidentResponse        — record immuable (P2.054)
```

### Règles métier clés

- **Détection de doublon** : `findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn` avec statuts ouverts (`DECLARED`, `ACKNOWLEDGED`, `IN_PROGRESS`) → `BusinessConflictException(MAINTENANCE_INCIDENT_DUPLICATE_OPEN)`.
- **Politique d'affectation** : `PartnerAssignmentPolicy.assignPartner()` — V1 = AAM systématiquement. Ajouter une implémentation `@Primary` pour de nouveaux prestataires.
- **Persistance avant transmission** : l'incident est `save()` avant l'appel SOAP. En cas d'échec, `partnerSyncStatus = FAILED` est persisté sans propagation de l'exception.
- **Deux events d'audit** : `ENTITY_CREATED` (domaine INTEGRATION) + `PARTNER_SYNC / TRANSMIT / SUCCESS|FAILURE`.

### Code d'erreur ajouté dans `ErrorCode`

`MAINTENANCE_INCIDENT_DUPLICATE_OPEN` — HTTP 409 — incident ouvert déjà existant sur le même équipement.

### Tests (14 tests, 0 échec — P2.054)

| Classe de test | Package | Nb tests |
|---|---|---|
| `MaintenanceIncidentDeclarationServiceTest` | `service/` | 8 |
| `MaintenanceIncidentControllerTest` | `web/` | 6 |

`MaintenanceIncidentDeclarationServiceTest` : même pattern que `ParkingSiteServiceTest` — `@MockitoSettings(LENIENT)` + `SecurityContextHolder` simulé + `throws Exception` sur les méthodes qui `verify(partnerPort, never()).createMaintenanceRequest(any())`.

### Documentation

- `docs/examples/maintenance-incident-endpoints.md` — contrat HTTP, exemples JSON, valeurs d'enum, règles métier.
