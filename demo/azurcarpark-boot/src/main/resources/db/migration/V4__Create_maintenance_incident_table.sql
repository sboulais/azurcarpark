-- =============================================================================
-- P2.053 — Création de la table des incidents d'équipement
-- =============================================================================
-- Un incident d'équipement matérialise une panne ou un dysfonctionnement
-- déclaré sur un équipement (barrière, capteur, etc.) d'un site de parking.
--
-- Règles :
--   - public_id est l'identifiant externe (UUID v4) ; id est réservé à JPA
--   - parking_site_code référence ParkingSite.code par valeur (pas de FK JPA)
--   - le modèle n'est pas limité à AAM : partner_code identifie le prestataire
--   - partner_request_id est NULL jusqu'à la transmission réussie
--   - toute déclaration reste traçable même en cas d'échec de transmission
--   - champs d'audit alimentés automatiquement par Spring Data JPA Auditing
-- =============================================================================

CREATE TABLE maintenance_incident
(
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    public_id           CHAR(36)     NOT NULL,
    parking_site_code   VARCHAR(50)  NOT NULL,
    barrier_code        VARCHAR(100) NOT NULL,
    incident_type       VARCHAR(50)  NOT NULL,
    severity            VARCHAR(20)  NOT NULL,
    status              VARCHAR(50)  NOT NULL DEFAULT 'DECLARED',
    description         VARCHAR(500) NULL,
    declared_by         VARCHAR(100) NOT NULL,
    declared_at         TIMESTAMP    NOT NULL,
    partner_code        VARCHAR(50)  NULL,
    partner_request_id  VARCHAR(100) NULL,
    transmission_status VARCHAR(30)  NOT NULL DEFAULT 'NONE',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by          VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by          VARCHAR(100) NOT NULL DEFAULT 'system',
    version             BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_maintenance_incident PRIMARY KEY (id),
    CONSTRAINT uk_maintenance_incident_public_id UNIQUE (public_id)
);

