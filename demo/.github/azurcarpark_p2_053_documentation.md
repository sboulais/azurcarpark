# Roadmap P2.053 — Créer le modèle de données des incidents d’équipement et du suivi prestataire

## Référence backlog

- **Tâche** : P2.053
- **User story associée** : US-18
- **Domaine** : Exploitation opérationnelle et maintenance
- **Libellé backlog** : Créer le modèle de données des incidents d’équipement et du suivi prestataire

---

## Objectif

Mettre en place le premier **modèle persistant** des incidents d’équipement de parking afin de disposer :

- d’un identifiant interne et d’un identifiant public stables ;
- d’un statut initial explicite ;
- d’un rattachement minimal au site, à l’équipement concerné et au déclarant ;
- d’un suivi du prestataire cible et de l’identifiant partenaire lorsqu’il existe ;
- d’un socle cohérent avec les conventions SQL, audit, erreurs et observabilité déjà posées sur le projet.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- architecture Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- conventions JPA / audit / erreurs déjà en place ;
- un module `azurcarpark-integration` dédié aux intégrations partenaires SOAP ;
- un premier contrat SOAP partenaire déjà défini pour **AAM — Azur Access Maintenance**.

Cette tâche vient **avant** l’implémentation complète du cas d’usage de déclaration et de transmission d’incident. Elle doit donc poser un modèle de données suffisamment propre pour supporter :

- la déclaration locale d’un incident ;
- la transmission ultérieure au prestataire ;
- le suivi de l’état de synchronisation avec le prestataire ;
- l’extension future à plusieurs prestataires de maintenance.

---

## Travail attendu du backlog

Le backlog demande explicitement de :

- créer le modèle de données des incidents d’équipement avec identifiant unique, statut initial, criticité, déclarant et horodatage ;
- prévoir le rattachement minimal au site, à l’équipement concerné et au prestataire cible sans limiter le modèle à AAM ;
- stocker les informations de transmission et l’identifiant de suivi partenaire lorsqu’ils existent.

La tâche est terminée si :

- un incident peut être persisté avec un identifiant unique et un statut initial explicite ;
- le schéma permet de conserver le lien entre incident interne, prestataire ciblé et identifiant partenaire éventuel ;
- des tests couvrent la persistance nominale et les contraintes obligatoires.

---

## Périmètre fonctionnel

### Inclus

- création d’une table métier d’incident de maintenance ;
- définition des champs obligatoires ;
- définition du statut initial ;
- prise en compte de la criticité ;
- conservation du déclarant et des dates utiles ;
- conservation du prestataire cible et de la référence partenaire éventuelle ;
- audit technique de base (`created_at`, `updated_at`, `created_by`, `updated_by`) ;
- tests de persistance et de contraintes minimales.

### Exclu à ce stade

- transmission SOAP effective vers un prestataire ;
- retry, timeout, circuit breaker et sécurité du client SOAP ;
- API REST de déclaration et de consultation ;
- historisation complète des changements d’état dans une table dédiée ;
- moteur d’assignation automatique du prestataire ;
- rejeu d’incident ou resoumission automatique.

---

## Décision d’architecture recommandée

### 1. Porter le modèle dans le périmètre de maintenance, sans le limiter à AAM

Le modèle doit être pensé pour **AAM comme premier prestataire de référence**, mais rester générique pour accueillir d’autres prestataires plus tard.

Conséquence directe :

- ne pas nommer un champ `aam_request_id` ;
- préférer un champ générique `partner_request_id` ;
- ne pas coder un enum ou une structure figée sur un seul prestataire ;
- conserver un champ stable de type `partner_code` ou équivalent.

### 2. Séparer le statut métier de l’état de transmission prestataire

Pour éviter de mélanger le suivi métier et le suivi technique, il est recommandé de distinguer :

- un **statut métier de l’incident** ;
- un **statut de transmission partenaire**.

Recommandation minimale :

- `incident_status` : cycle de vie fonctionnel de l’incident ;
- `partner_sync_status` : état de la transmission / synchronisation avec le prestataire.

Cette séparation évite des statuts ambigus du type *“incident en panne mais échec de transmission”* compressés dans un seul champ.

### 3. Référencer le site et l’équipement par identifiants stables, sans couplage fort inter-modules

Le projet impose des frontières de modules explicites. Pour cette raison, le modèle P2.053 ne doit pas créer trop tôt un couplage JPA fort avec d’autres domaines.

Recommandation :

- conserver le **site** par `parking_site_public_id` et/ou `parking_site_code` ;
- conserver l’**équipement** par `equipment_code` ;
- éviter à ce stade une relation JPA complexe dépendant d’un futur sous-domaine équipement non stabilisé.

### 4. Rester simple pour la V1 du modèle

Pour P2.053, une **table principale unique** suffit.

Une table d’historique dédiée pourra être ajoutée plus tard si le besoin de traçabilité fine des transitions devient explicite.

---

## Roadmap détaillée

### 1. Stabiliser le vocabulaire métier de l’incident

Avant de créer la table, définir clairement les concepts métier minimums.

À stabiliser :

- incident de maintenance ;
- équipement concerné ;
- site concerné ;
- déclarant ;
- prestataire cible ;
- identifiant partenaire ;
- statut incident ;
- statut de synchronisation partenaire ;
- criticité.

**Livrable** : glossaire minimal des champs et des statuts.

---

### 2. Définir la structure minimale du modèle de données

Définir précisément les colonnes de la table principale.

Champs recommandés :

- `id`
- `public_id`
- `parking_site_public_id`
- `parking_site_code`
- `equipment_code`
- `incident_type`
- `severity`
- `description`
- `incident_status`
- `partner_code`
- `partner_sync_status`
- `partner_request_id`
- `declared_by`
- `declared_at`
- `last_partner_sync_at`
- `created_at`
- `updated_at`
- `created_by`
- `updated_by`
- `version`

**Livrable** : modèle de table stabilisé.

---

### 3. Définir les statuts métiers et techniques

Définir un premier jeu de statuts simples et explicites.

#### Statut incident — recommandation

- `DECLARED`
- `ACKNOWLEDGED`
- `IN_PROGRESS`
- `RESOLVED`
- `CLOSED`
- `CANCELLED`

#### Statut de synchronisation partenaire — recommandation

- `NOT_SENT`
- `SENT`
- `ACKNOWLEDGED`
- `FAILED`

Le **statut initial** recommandé est :

- `incident_status = DECLARED`
- `partner_sync_status = NOT_SENT`

Cette convention permet de conserver la trace d’un incident même avant sa première transmission au prestataire.

**Livrable** : enums ou conventions de statuts documentées.

---

### 4. Définir les contraintes obligatoires

Les contraintes minimales à garantir sont :

- `public_id` unique ;
- `parking_site_public_id` obligatoire ;
- `equipment_code` obligatoire ;
- `incident_type` obligatoire ;
- `severity` obligatoire ;
- `incident_status` obligatoire ;
- `partner_sync_status` obligatoire ;
- `declared_by` obligatoire ;
- `declared_at` obligatoire.

Contraintes complémentaires recommandées :

- `partner_request_id` nullable ;
- `partner_code` nullable tant qu’aucun prestataire n’est encore choisi ;
- `description` nullable ou obligatoire selon l’arbitrage métier.

**Livrable** : liste des contraintes SQL et métier.

---

### 5. Créer la migration Flyway

Créer une migration dédiée, par exemple :

```text
V4__create_maintenance_incident_table.sql
```

La migration doit :

- créer la table de l’incident ;
- poser les contraintes d’unicité ;
- poser les colonnes d’audit ;
- poser la colonne `version` ;
- utiliser des types compatibles MySQL.

Points à couvrir :

- unicité de `public_id` ;
- index sur `parking_site_public_id` ;
- index sur `equipment_code` ;
- index sur `incident_status` ;
- index éventuel sur `partner_code` / `partner_request_id`.

**Livrable** : migration Flyway exécutable.

---

### 6. Créer l’entité JPA et le repository

Créer une entité de persistance cohérente avec le modèle du projet.

Recommandation :

- une entité `MaintenanceIncident` ;
- héritage depuis `AuditableEntity` si cohérent avec le socle déjà posé ;
- un `@Version` pour le verrouillage optimiste ;
- un repository dédié.

Méthodes minimales recommandées sur le repository :

- `findByPublicId(String publicId)`
- `findByPartnerCodeAndPartnerRequestId(String partnerCode, String partnerRequestId)`
- `existsByPublicId(String publicId)`

**Livrable** : entité et repository opérationnels.

---

### 7. Définir le modèle Java interne associé

Au-delà de l’entité JPA, stabiliser les types applicatifs qui porteront le vocabulaire de P2.053.

Exemples recommandés :

- `MaintenanceIncidentStatus`
- `PartnerSyncStatus`
- `MaintenanceIncidentType`
- `MaintenanceSeverity`

L’objectif est d’éviter la multiplication de chaînes libres dans le code métier.

**Livrable** : enums et types Java stabilisés.

---

### 8. Vérifier la cohérence avec P2.042 et P2.043

Le modèle P2.053 doit rester compatible avec le contrat SOAP déjà défini.

À vérifier explicitement :

- cohérence entre `incident_type` interne et les valeurs SOAP ;
- cohérence entre `severity` interne et les valeurs SOAP ;
- nommage générique des champs prestataire ;
- capacité à stocker `partner_request_id` renvoyé par le partenaire.

Cette étape ne consiste pas encore à transmettre l’incident, mais à garantir que le modèle ne bloquera pas P2.054 / P2.055.

**Livrable** : compatibilité validée avec le contrat partenaire.

---

### 9. Écrire les tests de persistance

Tests minimum recommandés :

- persistance nominale d’un incident complet ;
- rejet en cas d’absence d’un champ obligatoire ;
- unicité de `public_id` ;
- lecture par `public_id` ;
- lecture par couple `partner_code` / `partner_request_id` lorsqu’il est renseigné.

**Livrable** : tests repository / modèle couvrant les contraintes principales.

---

### 10. Documenter le modèle

Créer une documentation courte expliquant :

- le rôle de la table ;
- les champs obligatoires ;
- les statuts ;
- la séparation entre statut incident et statut de synchronisation ;
- les choix d’extensibilité multi-prestataires.

Exemple de fichier :

```text
docs/maintenance-incident-model.md
```

**Livrable** : documentation technique versionnée dans Git.

---

## Ordre conseillé de réalisation

1. Stabiliser le vocabulaire métier
2. Définir la structure minimale de la table
3. Définir les statuts
4. Définir les contraintes obligatoires
5. Créer la migration Flyway
6. Créer l’entité JPA
7. Créer le repository
8. Stabiliser les enums Java
9. Écrire les tests de persistance
10. Documenter

---

## Structure Java / SQL suggérée

```text
azurcarpark-integration
└── src/main/java/com/azurcarpark/demo/integration/
    ├── application/
    │   └── model/
    │       ├── MaintenanceIncidentStatus.java
    │       ├── PartnerSyncStatus.java
    │       ├── MaintenanceIncidentType.java
    │       └── MaintenanceSeverity.java
    └── infrastructure/
        └── persistence/
            ├── MaintenanceIncident.java
            └── MaintenanceIncidentRepository.java

azurcarpark-boot
└── src/main/resources/db/migration/
    └── V4__create_maintenance_incident_table.sql
```

Structure indicative uniquement.

---

## Définition de terminé

La tâche P2.053 est terminée si :

- la table d’incident de maintenance existe ;
- un incident peut être persisté avec un identifiant unique et un statut initial explicite ;
- le modèle conserve le site, l’équipement, la criticité, le déclarant et les dates utiles ;
- le modèle permet d’associer un prestataire cible et une référence partenaire éventuelle ;
- le modèle n’est pas limité à AAM ;
- les tests de persistance principaux passent ;
- la documentation minimale existe.

---

## Recommandations de mise en œuvre

- rester générique côté prestataire ;
- ne pas mélanger état métier et état technique de transmission ;
- éviter les relations inter-modules trop fortes à ce stade ;
- privilégier `public_id` comme identifiant externe ;
- garder l’historisation détaillée pour une étape ultérieure si elle n’est pas encore demandée ;
- ne pas attendre P2.054 pour rendre le modèle cohérent avec le contrat SOAP déjà posé.

---

## Prochaine étape logique après P2.053

Une fois P2.053 terminé, la suite naturelle pourra être :

- créer le cas d’usage de **déclaration d’incident** ;
- brancher la **transmission au prestataire** ;
- exposer l’API REST de déclaration ;
- enrichir ensuite le suivi de statut et la consultation opérationnelle.
