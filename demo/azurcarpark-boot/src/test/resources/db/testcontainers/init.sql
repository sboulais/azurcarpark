-- =============================================================================
-- AzurCarPark — Script d'initialisation Testcontainers
-- =============================================================================
-- Consolide V1__Create_parking_table.sql et V2__Add_audit_columns_parking.sql
-- en une seule passe exécutée au démarrage du conteneur MySQL (avant Spring Boot).
--
-- Flyway est désactivé dans le profil "test" (application-test.yml) : le schéma
-- est entièrement géré ici pour les tests d'intégration Testcontainers.
-- =============================================================================

CREATE TABLE parking
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    public_id      CHAR(36)     NOT NULL,
    code           VARCHAR(50)  NOT NULL,
    name           VARCHAR(150) NOT NULL,
    description    VARCHAR(500) NULL,
    address_line_1 VARCHAR(255) NULL,
    address_line_2 VARCHAR(255) NULL,
    postal_code    VARCHAR(20)  NULL,
    city           VARCHAR(100) NULL,
    country_code   CHAR(2)      NOT NULL DEFAULT 'FR',
    timezone       VARCHAR(50)  NOT NULL DEFAULT 'Europe/Paris',
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version        BIGINT       NOT NULL DEFAULT 0,
    created_by     VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by     VARCHAR(100) NOT NULL DEFAULT 'system',
    CONSTRAINT pk_parking PRIMARY KEY (id),
    CONSTRAINT uk_parking_public_id UNIQUE (public_id),
    CONSTRAINT uk_parking_code UNIQUE (code)
);

