-- =============================================================================
-- P1.008 — Création de la table du site de parking
-- =============================================================================
-- Un site de parking est une entité métier de référentiel représentant
-- un emplacement physique distinct du parking logique.
--
-- Règles :
--   - code unique dans tout le référentiel (uk_parking_site_code)
--   - suppression physique non autorisée — désactivation via is_active
--   - champs d'audit alimentés automatiquement par Spring Data JPA Auditing
-- =============================================================================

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

