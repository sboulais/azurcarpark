# AzurCarPark — Project Context for GitHub Copilot

## 1. Project purpose
AzurCarPark is a demonstration project for a parking management business application.
The target domain is the management of:
- parkings and parking sites
- subscriptions and subscribers
- reservations
- billing and financial operations
- partner integrations
- security and audit

The project is intended to support the Régie Parcs d’Azur use case.
The current focus is on the **business backend**, not on end-user interfaces.

## 2. Main technical stack
- Java 21
- Spring Boot 4.x parent currently configured in Maven
- Maven multi-module project
- MySQL 8
- Flyway migrations executed via **Maven plugin**
- REST API
- SOAP client integrations planned later
- AWS target deployment later, but not needed for current coding tasks

## 3. Root package
The root Java package is:

```java
com.azurcarpark.demo
```

All generated code must stay under this package root.

## 4. Maven modules
The project is a **modular monolith**, not a microservices system.
There is one deployable Spring Boot application and several domain modules.

Modules:
- `azurcarpark-parent`
- `azurcarpark-common`
- `azurcarpark-securite`
- `azurcarpark-referentiel`
- `azurcarpark-abonnements`
- `azurcarpark-reservations`
- `azurcarpark-finance`
- `azurcarpark-integration`
- `azurcarpark-boot`

### Module responsibilities
- `azurcarpark-common`: shared technical classes only
- `azurcarpark-securite`: security, authorization, audit
- `azurcarpark-referentiel`: parking reference domain
- `azurcarpark-abonnements`: subscribers and subscriptions
- `azurcarpark-reservations`: reservation domain
- `azurcarpark-finance`: billing and payments
- `azurcarpark-integration`: partner integrations, especially SOAP
- `azurcarpark-boot`: Spring Boot entrypoint and runtime assembly

## 5. Current implementation strategy
Current development is focused on building the first vertical slice around the `parking` domain.

The expected path is:
1. MySQL schema migration
2. JPA entity
3. Spring Data repository
4. application service
5. DTOs and mapping
6. REST controller
7. error handling
8. tests

## 6. Database strategy
Flyway is retained, but **used through Maven**, not automatically at Spring Boot startup.

### Important rule
Use:

```bash
./mvnw -pl azurcarpark-boot flyway:migrate
```

before starting the application when schema changes are needed.

### Migration location
SQL migration files are stored in:

```text
azurcarpark-boot/src/main/resources/db/migration
```

### Migration naming convention
Use names like:

```text
V1__create_table_parking.sql
V2__add_unique_index_on_parking_code.sql
V3__create_table_parking_site.sql
```

## 7. Current database baseline
A `parking` table already exists in the schema/migration work.
Future generated code should align with this model.

Typical expected columns are:
- `id`
- `public_id`
- `code`
- `name`
- `is_active`
- `created_at`
- `updated_at`
- `version`

## 8. Spring Boot runtime conventions
The main application class is in:

```text
azurcarpark-boot/src/main/java/com/azurcarpark/demo/DemoApplication.java
```

Profiles used:
- `dev`
- `test`
- `recette`
- `prod`

For now, focus on `dev` and `test`.

## 9. Configuration conventions
- externalize configuration
- do not hardcode secrets in Java code
- use `application.yml` plus profile-specific files
- MySQL connection is configured in `application-dev.yml`
- tests may rely on a dedicated profile and later Testcontainers if needed

## 10. Java coding conventions
When generating code:
- use clear and explicit class names
- prefer small focused classes
- avoid mixing business logic into controllers
- avoid anemic naming like `Utils`, `Manager`, `ServiceImpl` unless justified
- keep domain logic in domain/application layers
- use constructor injection
- prefer immutable DTOs when possible
- add meaningful method names

### Naming examples
- entity: `ParkingEntity`
- repository: `ParkingRepository`
- request DTO: `CreateParkingRequest`
- response DTO: `ParkingResponse`
- mapper: `ParkingMapper`
- controller: `ParkingController`
- handler: `GlobalExceptionHandler`

## 11. REST API conventions
Use REST endpoints under:

```text
/api/v1
```

Examples:
- `POST /api/v1/parkings`
- `GET /api/v1/parkings/{publicId}`
- `GET /api/v1/parkings?active=true`

### API rules
- do not expose JPA entities directly
- always use request/response DTOs
- return consistent HTTP status codes
- validations must be explicit

## 12. Error handling conventions
The project expects standardized API error responses.

Errors to normalize:
- validation errors → `400`
- business conflicts → `409`
- not found → `404`
- access denied → `403`
- unexpected technical errors → `500`

Expected components:
- `ApiErrorResponse`
- `ApiFieldError`
- `ErrorCode`
- `GlobalExceptionHandler`

Technical details must be logged, but not exposed directly in API responses.

## 13. JPA and persistence conventions
- use Spring Data JPA
- map tables explicitly with `@Table`
- use `@Version` when a `version` column exists
- use `ddl-auto=validate` once mappings exist
- schema evolution must go through Flyway migrations

## 14. Testing expectations
Expected tests:
- repository tests
- service tests
- controller/API tests
- context load test

Testing guidelines:
- write focused tests
- prefer clear Arrange/Act/Assert structure
- test business rules and error cases
- avoid over-mocking simple repository scenarios when integration tests are better

## 15. What Copilot should optimize for
When suggesting code, prioritize:
- correctness
- maintainability
- consistency with the current module structure
- consistency with package `com.azurcarpark.demo`
- readability for a small backend team
- incremental delivery for a demonstration project

## 16. What Copilot should avoid
Avoid generating:
- microservice-specific infrastructure
- unnecessary complexity
- CQRS/event-sourcing unless explicitly requested
- direct exposure of entities in REST
- hardcoded credentials
- duplicated code across modules
- generic placeholder code with no domain meaning

## 17. Current priority items
The immediate priority is to help implement the first `parking` slice in the `referentiel` domain, including:
- Flyway migration alignment
- `ParkingEntity`
- `ParkingRepository`
- basic service layer
- DTOs and mapping
- minimal REST endpoint
- standardized error handling
- tests

## 18. Preferred Copilot behavior
When asked to generate code:
- stay inside the correct Maven module
- respect package names strictly
- generate production-like code, not tutorial code
- include imports
- include annotations
- keep code concise but complete
- prefer concrete names over placeholders
- align with existing conventions in the repository

