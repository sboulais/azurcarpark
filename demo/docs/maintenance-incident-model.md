# Modèle de données — Incidents d'équipement (P2.053)

Documentation technique de la table `maintenance_incident` et des types Java associés,
implémentés dans le module `azurcarpark-integration`.

---

## Rôle du modèle

La table `maintenance_incident` persiste les incidents de panne ou de dysfonctionnement
déclarés sur un équipement (barrière, capteur, portique, etc.) d'un site de parking.

Un incident est indépendant du prestataire de maintenance : le modèle supporte plusieurs
prestataires (AAM, BRM, etc.) via un champ `partner_code` générique.

---

## Champs obligatoires

| Champ Java              | Colonne SQL               | Contrainte          | Description |
|-------------------------|---------------------------|---------------------|-------------|
| `publicId`              | `public_id CHAR(36)`      | UNIQUE, non modif.  | Identifiant externe UUID v4 — exposé dans les APIs |
| `parkingSitePublicId`   | `parking_site_public_id CHAR(36)` | NOT NULL, non modif. | UUID du site de parking concerné |
| `parkingSiteCode`       | `parking_site_code VARCHAR(50)`   | NOT NULL            | Code métier du site (lisibilité logs) |
| `equipmentCode`         | `equipment_code VARCHAR(100)`     | NOT NULL            | Code de l'équipement en panne (générique) |
| `incidentType`          | `incident_type VARCHAR(50)`       | NOT NULL            | Type d'incident (valeurs `MaintenanceIncidentType`) |
| `severity`              | `severity VARCHAR(20)`            | NOT NULL            | Criticité (valeurs `MaintenanceSeverity`) |
| `incidentStatus`        | `incident_status VARCHAR(50)`     | NOT NULL, défaut `DECLARED` | Statut métier du cycle de vie |
| `partnerSyncStatus`     | `partner_sync_status VARCHAR(30)` | NOT NULL, défaut `NOT_SENT` | Statut de synchronisation avec le prestataire |
| `declaredBy`            | `declared_by VARCHAR(100)`        | NOT NULL            | Identifiant du déclarant |
| `declaredAt`            | `declared_at TIMESTAMP`           | NOT NULL            | Horodatage de déclaration |

## Champs optionnels

| Champ Java            | Colonne SQL                        | Description |
|-----------------------|------------------------------------|-------------|
| `description`         | `description VARCHAR(500)`         | Description libre fournie par le déclarant |
| `partnerCode`         | `partner_code VARCHAR(50)`         | Code du prestataire cible (`"AAM"`, `"BRM"`, etc.) — null avant assignation |
| `partnerRequestId`    | `partner_request_id VARCHAR(100)`  | Identifiant attribué par le partenaire — null avant transmission réussie |
| `lastPartnerSyncAt`   | `last_partner_sync_at TIMESTAMP`   | Horodatage de la dernière synchronisation partenaire |

## Champs d'audit (hérités de `AuditableEntity`)

| Colonne SQL                         | Rempli par |
|-------------------------------------|------------|
| `created_at` / `updated_at`         | Spring Data JPA Auditing |
| `created_by` / `updated_by`         | `AuditorAwareImpl` |
| `version BIGINT`                    | Verrouillage optimiste `@Version` |

---

## Statuts

### `MaintenanceIncidentStatus` — cycle de vie métier

```
DECLARED → ACKNOWLEDGED → IN_PROGRESS → RESOLVED → CLOSED
         ↘                           ↘ CANCELLED
           CANCELLED
```

| Valeur         | Description |
|----------------|-------------|
| `DECLARED`     | **Statut initial** — incident déclaré localement, pas encore traité par le prestataire |
| `ACKNOWLEDGED` | Prestataire a accusé réception |
| `IN_PROGRESS`  | Intervention en cours |
| `RESOLVED`     | Incident résolu par le prestataire |
| `CLOSED`       | Dossier fermé administrativement après résolution |
| `CANCELLED`    | Incident annulé (avant ou après transmission) |

### `PartnerSyncStatus` — état de synchronisation technique

```
NOT_SENT → SENT → ACKNOWLEDGED
         ↘ FAILED
```

| Valeur         | Description |
|----------------|-------------|
| `NOT_SENT`     | **Statut initial** — aucune transmission effectuée |
| `SENT`         | Transmission réussie — `partnerRequestId` disponible |
| `ACKNOWLEDGED` | Partenaire a explicitement accusé réception |
| `FAILED`       | Transmission échouée — incident traçable, rejeu possible (P2.045) |

> **Règle de traçabilité** : un statut `FAILED` ne supprime pas l'incident.
> Le modèle est conçu pour conserver toute déclaration, même en cas d'échec de transmission.

---

## Séparation statut métier / statut technique

La séparation entre `incidentStatus` (métier) et `partnerSyncStatus` (technique) est
intentionnelle. Elle évite les ambiguïtés du type :

| Situation | incidentStatus | partnerSyncStatus |
|-----------|----------------|-------------------|
| Incident déclaré, jamais transmis | `DECLARED` | `NOT_SENT` |
| Transmission échouée | `DECLARED` | `FAILED` |
| Transmis, en attente de réponse partenaire | `DECLARED` | `SENT` |
| Partenaire en train d'intervenir | `IN_PROGRESS` | `ACKNOWLEDGED` |
| Résolu et fermé | `CLOSED` | `ACKNOWLEDGED` |

---

## Extensibilité multi-prestataires

Le modèle est conçu pour supporter plusieurs prestataires de maintenance :

- `partner_code` est une chaîne libre (`"AAM"`, `"BRM"`, etc.)
- `partner_request_id` est le format arbitraire de l'identifiant partenaire
- Aucune dépendance directe aux classes générées AAM (SOAP)

Pour ajouter un nouveau prestataire, aucune modification du schéma n'est nécessaire.

---

## Référencement du site sans FK inter-modules

Le site de parking est référencé par **valeur** (pas de FK JPA) :
- `parking_site_public_id` → identifiant stable externe
- `parking_site_code` → code métier lisible dans les logs

Cette approche respecte la règle d'architecture : les modules métier ne se dépendent
pas entre eux (seul `azurcarpark-boot` assemble les modules).

---

## Indexes SQL

| Index | Colonne | Usage |
|-------|---------|-------|
| `uk_maintenance_incident_public_id` | `public_id` | Unicité de l'identifiant externe |
| `idx_mi_parking_site_public_id` | `parking_site_public_id` | Recherche par site |
| `idx_mi_equipment_code` | `equipment_code` | Recherche par équipement |
| `idx_mi_incident_status` | `incident_status` | Filtrage par statut métier |

---

## Repository — méthodes disponibles

| Méthode | Usage |
|---------|-------|
| `findByPublicId(String)` | Lecture standard par UUID externe |
| `existsByPublicId(String)` | Vérification d'existence |
| `findByParkingSiteCodeAndEquipmentCodeAndIncidentStatusIn(...)` | Détection de doublons actifs (P2.054) |
| `findByPartnerCodeAndPartnerRequestId(String, String)` | Réconciliation réponse partenaire (P2.055) |
| `findByPartnerSyncStatus(PartnerSyncStatus)` | Identifier les incidents à rejouer (P2.054+) |

---

## Migration Flyway

`V4__Create_maintenance_incident_table.sql` dans `azurcarpark-boot/src/main/resources/db/migration/`.

Le script `azurcarpark-boot/src/test/resources/db/testcontainers/init.sql` a été mis à jour
en conséquence (règle de maintenance : répercuter chaque nouvelle migration).

---

## Prochaines étapes

- **P2.054** — déclaration d'incident + transmission SOAP au prestataire AAM
- **P2.055** — mise à jour du statut depuis la réponse partenaire
- **P2.045** — rejeu des incidents en `FAILED`

