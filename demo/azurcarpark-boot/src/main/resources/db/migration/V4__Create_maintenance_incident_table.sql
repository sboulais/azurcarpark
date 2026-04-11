-- =============================================================================
-- P2.053 — Création de la table des incidents d'équipement
-- =============================================================================
-- Un incident d'équipement matérialise une panne ou un dysfonctionnement
-- déclaré sur un équipement (barrière, capteur, etc.) d'un site de parking.
--
-- Règles :
--   - public_id est l'identifiant externe (UUID v4) ; id est réservé à JPA
--   - parking_site_public_id + parking_site_code référencent ParkingSite par valeur (pas de FK JPA)
--   - equipment_code est générique : non limité aux barrières AAM
--   - le modèle n'est pas limité à AAM : partner_code identifie le prestataire
--   - partner_request_id est NULL jusqu'à la transmission réussie
--   - toute déclaration reste traçable même en cas d'échec de transmission
--   - incident_status : cycle de vie métier de l'incident (DECLARED par défaut)
--   - partner_sync_status : état de synchronisation technique (NOT_SENT par défaut)
--   - champs d'audit alimentés automatiquement par Spring Data JPA Auditing
-- =============================================================================

CREATE TABLE maintenance_incident
(
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    public_id             CHAR(36)     NOT NULL,
    parking_site_public_id CHAR(36)    NOT NULL,
    parking_site_code     VARCHAR(50)  NOT NULL,
    equipment_code        VARCHAR(100) NOT NULL,
    incident_type         VARCHAR(50)  NOT NULL,
    severity              VARCHAR(20)  NOT NULL,
    incident_status       VARCHAR(50)  NOT NULL DEFAULT 'DECLARED',
    description           VARCHAR(500) NULL,
    declared_by           VARCHAR(100) NOT NULL,
    declared_at           TIMESTAMP    NOT NULL,
    partner_code          VARCHAR(50)  NULL,
    partner_sync_status   VARCHAR(30)  NOT NULL DEFAULT 'NOT_SENT',
    partner_request_id    VARCHAR(100) NULL,
    last_partner_sync_at  TIMESTAMP    NULL,
    created_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by            VARCHAR(100) NOT NULL DEFAULT 'system',
    updated_by            VARCHAR(100) NOT NULL DEFAULT 'system',
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_maintenance_incident PRIMARY KEY (id),
    CONSTRAINT uk_maintenance_incident_public_id UNIQUE (public_id)
);

CREATE INDEX idx_mi_parking_site_public_id ON maintenance_incident (parking_site_public_id);
CREATE INDEX idx_mi_equipment_code        ON maintenance_incident (equipment_code);
CREATE INDEX idx_mi_incident_status       ON maintenance_incident (incident_status);
