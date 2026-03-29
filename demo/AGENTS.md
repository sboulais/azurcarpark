# AGENTS.md — AzurCarPark

Application de gestion des parkings de la métropole de Nice (Java 21 + Spring Boot 4).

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

---

## Commandes essentielles

```powershell
# Build complet (tous les modules)
./mvnw clean install

# Build sans les tests
./mvnw clean install -DskipTests

# Lancer l'application (profil dev)
./mvnw spring-boot:run -pl azurcarpark-boot -Dspring-boot.run.profiles=dev

# Lancer les tests d'intégration (Testcontainers — nécessite Docker)
./mvnw verify -pl azurcarpark-boot

# Appliquer les migrations Flyway manuellement vers la base locale
./mvnw flyway:migrate -pl azurcarpark-boot
```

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
            .withPassword("azurcarpark");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }
}
```

- Profil `test` active Flyway et désactive `show-sql`.
- Docker est requis pour faire tourner les tests Testcontainers.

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

---

## Conventions de code

- **Java 21** obligatoire — utiliser les fonctionnalités modernes (records, sealed classes, pattern matching, etc.).
- Nouveau code métier → créer le bean dans le module fonctionnel correspondant, **pas dans `azurcarpark-boot`**.
- Les classes partagées (exceptions, DTOs communs) vont dans `azurcarpark-common`.
- Le package racine est `com.azurcarpark.demo` suivi du nom du module (ex. `com.azurcarpark.demo.common`).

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
- Flyway Maven plugin configuré dans `azurcarpark-boot/pom.xml` pour les migrations manuelles vers une base locale.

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

### Tests de sécurité (`SecurityConfigTest`)

Contexte minimal `@ExtendWith(SpringExtension.class)` + `@WebAppConfiguration` + `@ContextConfiguration` — sans `@SpringBootApplication`, sans base de données.

- **`httpBasic(user, pwd)`** → teste l'authentification réelle (credentials valides/invalides).
- **`@WithMockUser(roles = "...")`** → teste les règles d'autorisation (contexte pré-injecté, fiable en Spring Security 7).

