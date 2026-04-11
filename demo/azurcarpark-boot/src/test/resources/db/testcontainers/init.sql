-- =============================================================================
-- AzurCarPark — Script d'initialisation Testcontainers
-- =============================================================================
-- Consolide V1__Create_parking_table.sql, V2__Add_audit_columns_parking.sql,
-- V3__Create_parking_site_table.sql et V4__Create_maintenance_incident_table.sql
-- en une seule passe exécutée au démarrage du conteneur MySQL (avant Spring Boot).
--
-- Flyway est désactivé dans le profil "test" (application-test.yml) : le schéma
-- est entièrement géré ici pour les tests d'intégration Testcontainers.
--
-- Règle de maintenance : à chaque nouvelle migration Flyway, répercuter ici.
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

-- V3__Create_parking_site_table.sql — P1.008
CREATE TABLE parking_site
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    public_id  CHAR(36)     NOT NULL,
    code       VARCHAR(50)  NOT NULL,
    name       VARCHAR(150) NOT NULL,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by VARCHAR(100) NOT NULL DEFAULT 'system',
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_parking_site PRIMARY KEY (id),
    CONSTRAINT uk_parking_site_public_id UNIQUE (public_id),
    CONSTRAINT uk_parking_site_code UNIQUE (code)
);

-- V4__Create_maintenance_incident_table.sql — P2.053
CREATE TABLE maintenance_incident
(
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    public_id              CHAR(36)     NOT NULL,
    parking_site_public_id CHAR(36)     NOT NULL,
    parking_site_code      VARCHAR(50)  NOT NULL,
    equipment_code         VARCHAR(100) NOT NULL,
    incident_type          VARCHAR(50)  NOT NULL,
    severity               VARCHAR(20)  NOT NULL,
    incident_status        VARCHAR(50)  NOT NULL DEFAULT 'DECLARED',
    description            VARCHAR(500) NULL,
    declared_by            VARCHAR(100) NOT NULL,
    declared_at            TIMESTAMP    NOT NULL,
    partner_code           VARCHAR(50)  NULL,
    partner_sync_status    VARCHAR(30)  NOT NULL DEFAULT 'NOT_SENT',
    partner_request_id     VARCHAR(100) NULL,
    last_partner_sync_at   TIMESTAMP    NULL,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by             VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by             VARCHAR(100) NOT NULL DEFAULT 'system',
    version                BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_maintenance_incident PRIMARY KEY (id),
    CONSTRAINT uk_maintenance_incident_public_id UNIQUE (public_id)
);

CREATE INDEX idx_mi_parking_site_public_id ON maintenance_incident (parking_site_public_id);
CREATE INDEX idx_mi_equipment_code         ON maintenance_incident (equipment_code);
CREATE INDEX idx_mi_incident_status        ON maintenance_incident (incident_status);

