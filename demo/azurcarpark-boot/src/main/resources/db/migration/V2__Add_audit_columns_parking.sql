-- P1.006 — Ajout des colonnes d'audit sur la table parking
-- Prérequis pour que l'entité Parking puisse étendre AuditableEntity.
ALTER TABLE parking
    ADD COLUMN created_by VARCHAR(100) NOT NULL DEFAULT 'system',
    ADD COLUMN updated_by VARCHAR(100) NOT NULL DEFAULT 'system';

