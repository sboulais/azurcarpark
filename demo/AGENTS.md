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
- Par défaut : `country_code = 'FR'`, `timezone = 'Europe/Paris'`.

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

### Contrat JSON — `ApiErrorResponse`

Record immuable (`azurcarpark-common/…/error/ApiErrorResponse.java`) renvoyé pour toutes les erreurs :
`timestamp`, `status`, `error`, `code` (`ErrorCode`), `message`, `path`, `details` (liste de `ApiFieldError` pour les erreurs `@Valid`).

### Ajouter un code d'erreur

Ajouter une constante dans l'enum `ErrorCode` (`azurcarpark-common/…/error/ErrorCode.java`), dans la catégorie correspondante (Validation / Conflits métier / Ressources absentes / Sécurité / Technique).

---

## Points d'intégration externes

- `azurcarpark-integration` : clients **SOAP** vers des partenaires externes. Tout appel sortant passe par ce module.
- Flyway Maven plugin configuré dans `azurcarpark-boot/pom.xml` pour les migrations manuelles vers une base locale.

