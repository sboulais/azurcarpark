# Roadmap P2.054 — Implémenter la déclaration d’incident et sa transmission au prestataire de maintenance

## Référence backlog

- **Tâche** : P2.054
- **User story associée** : US-18
- **Domaine** : Exploitation opérationnelle et maintenance
- **Libellé backlog** : Implémenter la déclaration d’incident et sa transmission au prestataire de maintenance

---

## Travail attendu

Le backlog prévoit explicitement de :

- implémenter le cas d’usage de déclaration d’incident avec validations des champs obligatoires et détection de doublon ouvert sur un même équipement ;
- appliquer la règle d’affectation du prestataire cible en gardant **AAM** comme premier prestataire de référence sans enfermer le modèle ;
- exposer l’API REST de création d’incident et déclencher l’appel au port partenaire de maintenance.

---

## Critères de terminé du backlog

La tâche est terminée si :

- un incident valide est créé avec un identifiant unique, un statut initial et une trace de transmission ;
- une tentative de déclaration incohérente ou en doublon est refusée avec une erreur exploitable ;
- les tests couvrent la création nominale, le refus métier et le cas d’échec de transmission initiale.

---

## Objectif

Mettre en place le premier **cas d’usage métier complet** de déclaration d’incident sur un équipement de parking afin de permettre à un agent habilité de :

- déclarer un incident de maintenance via une API REST ;
- persister immédiatement la déclaration dans le système ;
- sélectionner le prestataire cible selon une règle d’affectation maîtrisée ;
- transmettre la demande initiale au prestataire de maintenance ;
- conserver une trace cohérente du résultat initial de cette transmission.

Cette tâche doit transformer le socle posé en **P2.053** et **P2.043** en une première tranche verticale démontrable, sans encore couvrir :

- la mise à jour ultérieure du statut depuis le prestataire ;
- la consultation détaillée du suivi d’incident ;
- le rejeu ou la reprise d’erreur avancée.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- une architecture Maven multi-modules sous le package racine `com.azurcarpark.demo` ;
- une API REST sécurisée et un contrat d’erreur standardisé ;
- un socle d’audit et de corrélation des requêtes ;
- un module `azurcarpark-integration` dédié aux intégrations SOAP partenaires ;
- un premier contrat SOAP et un premier client technique déjà posés autour de **AAM — Azur Access Maintenance**. 

Dans l’état actuel du projet :

- **P2.053** a posé le modèle de données des incidents et du suivi prestataire ;
- **P2.042** a défini le contrat SOAP et les mappings ;
- **P2.043** a rendu le client SOAP exécutable et capable de gérer les erreurs techniques et fonctionnelles ;
- les conventions REST, sécurité, audit et observabilité sont déjà disponibles pour encadrer l’exposition du cas d’usage.

P2.054 vient donc au-dessus de ce socle pour réaliser la **déclaration métier** et son **envoi initial** vers le prestataire cible. Il prépare naturellement :

- **P2.055** pour les mises à jour de statut venant du prestataire ;
- **P2.056** pour la consultation opérationnelle du suivi d’incident.

---

## Règles de gestion à couvrir

Les règles backlog et de domaine à respecter sont les suivantes :

- une déclaration d’incident doit être rattachée au minimum à un **site**, un **équipement**, un **type d’incident**, un **niveau de criticité** et un **déclarant** ;
- la régie peut faire appel à plusieurs prestataires : **AAM** est le premier prestataire de référence, mais le modèle et le cas d’usage ne doivent pas être limités à lui ;
- un incident similaire déjà **ouvert** sur le même équipement ne doit pas conduire à un doublon silencieux ;
- toute déclaration doit rester traçable, y compris si la transmission initiale vers le prestataire échoue ;
- la déclaration locale d’incident est un **fait métier** : un échec de transmission partenaire ne doit donc pas faire disparaître l’incident déjà créé.

---

## Périmètre fonctionnel

### Inclus

- contrat d’entrée REST pour la déclaration d’incident ;
- validation des champs obligatoires ;
- détection d’un doublon ouvert sur un même équipement ;
- création et persistance locale de l’incident ;
- détermination du prestataire cible ;
- construction de la commande interne vers le port de maintenance partenaire ;
- appel au port partenaire de maintenance ;
- mise à jour des informations de transmission initiale ;
- réponse REST cohérente avec le résultat métier local ;
- tests unitaires et tests d’intégration ciblés.

### Exclu à ce stade

- récupération périodique ou entrante du statut partenaire ;
- consultation détaillée d’un incident existant ;
- rejeu manuel ou automatique d’une transmission en échec ;
- règles d’affectation prestataire avancées et paramétrables ;
- historisation détaillée des transitions d’état dans une table dédiée ;
- traitement asynchrone avancé via file de messages ou ordonnanceur.

---

## Décision d’architecture recommandée

### 1. Traiter la déclaration d’incident comme un cas d’usage métier local

La création d’un incident doit d’abord produire un **enregistrement local fiable**.

Conséquence directe :

- l’incident est persisté avant ou au plus tard indépendamment du succès SOAP ;
- l’échec de transmission initiale met à jour l’état de synchronisation, mais ne supprime pas l’incident ;
- le système évite ainsi les doublons provoqués par un client qui retenterait la création en pensant qu’elle a échoué entièrement.

### 2. Garder la séparation entre métier, persistance et intégration SOAP

Le cas d’usage doit être structuré selon trois responsabilités :

- **service applicatif** de déclaration ;
- **persistance** de l’incident ;
- **port partenaire** pour l’envoi SOAP.

Le service applicatif orchestre, mais ne connaît pas les détails CXF ni les classes SOAP générées.

### 3. Rester générique côté prestataire

AAM est le premier prestataire de référence, mais la logique de déclaration ne doit pas être codée comme si AAM était l’unique partenaire possible.

Recommandation :

- créer une petite stratégie ou politique d’affectation, même simple ;
- retourner un `partnerCode` générique ;
- appeler le contrat interne `PartnerMaintenancePort`, et non un type technique spécifique à AAM dans la couche métier.

### 4. Exposer une API REST simple et cohérente

Le cas d’usage doit être exposé via une route REST stable, en anglais, versionnée et cohérente avec les conventions déjà retenues.

Recommandation :

- `POST /api/v1/maintenance-incidents`

Réponse nominale recommandée :

- `201 Created`
- header `Location`
- corps de réponse contenant au minimum l’identifiant public, le statut incident et l’état de synchronisation partenaire.

### 5. Ne pas mélanger transmission initiale et suivi ultérieur

P2.054 couvre la **déclaration** et la **première transmission**.

Il ne faut pas déjà construire ici tout le cycle de suivi prestataire. Le résultat de l’appel initial doit seulement permettre de :

- conserver la référence partenaire si elle existe ;
- marquer l’état initial de synchronisation ;
- préparer les mises à jour futures prises en charge en **P2.055**.

---

## Roadmap détaillée

### 1. Stabiliser le contrat d’entrée du cas d’usage

Définir les données minimales de la déclaration.

Champs recommandés :

- `parkingSitePublicId`
- `parkingSiteCode` si nécessaire pour l’intégration
- `equipmentCode`
- `incidentType`
- `severity`
- `description`

Le déclarant ne doit pas nécessairement être fourni par le client si l’utilisateur authentifié peut être déduit du contexte de sécurité.

**Livrable** : contrat d’entrée métier stabilisé.

---

### 2. Définir le DTO REST de création

Créer un DTO REST dédié, par exemple :

- `CreateMaintenanceIncidentRequest`

Le DTO doit porter uniquement les données nécessaires à la déclaration.

Il est recommandé d’utiliser :

- validation Bean Validation ;
- messages d’erreur cohérents avec le contrat standard du projet ;
- enums internes stables pour `incidentType` et `severity`.

**Livrable** : DTO REST d’entrée validable.

---

### 3. Définir la réponse REST de création

Créer un DTO de sortie clair, par exemple :

- `MaintenanceIncidentResponse`

Champs minimaux recommandés :

- `publicId`
- `incidentStatus`
- `partnerCode`
- `partnerSyncStatus`
- `partnerRequestId`
- `declaredAt`

La réponse doit permettre au client de comprendre immédiatement :

- que l’incident a bien été créé ;
- s’il a déjà été transmis ;
- si une référence partenaire existe déjà.

**Livrable** : DTO REST de sortie stabilisé.

---

### 4. Définir la règle de détection des doublons ouverts

Avant d’enregistrer une nouvelle déclaration, le service doit vérifier s’il existe déjà un incident ouvert jugé équivalent.

Règle minimale recommandée :

- même `parkingSitePublicId`
- même `equipmentCode`
- statut incident encore ouvert

Selon la précision souhaitée, on peut aussi inclure :

- `incidentType`

Les statuts considérés comme ouverts doivent être explicitement listés.

**Livrable** : règle de doublon documentée et testable.

---

### 5. Définir la politique d’affectation du prestataire cible

Créer une politique simple, par exemple :

- `PartnerAssignmentPolicy`

Pour la première itération, la règle peut être volontairement simple :

- AAM pour tous les incidents de barrières

Mais l’implémentation doit déjà permettre une évolution future selon :

- le site ;
- le type d’équipement ;
- le type d’incident.

**Livrable** : politique d’affectation simple et extensible.

---

### 6. Créer le service applicatif de déclaration

Créer un service du type :

- `MaintenanceIncidentDeclarationService`

Responsabilités attendues :

- valider la demande métier ;
- vérifier l’absence de doublon bloquant ;
- déterminer le prestataire cible ;
- créer l’entité incident ;
- initialiser les statuts ;
- déclencher la transmission partenaire ;
- mettre à jour l’état de synchronisation ;
- retourner le résultat REST ou applicatif attendu.

**Livrable** : service applicatif central du cas d’usage.

---

### 7. Persister l’incident avec un état initial cohérent

Au moment de la création, l’incident doit être enregistré avec des valeurs initiales explicites.

Recommandation minimale :

- `incidentStatus = DECLARED`
- `partnerSyncStatus = NOT_SENT`

Une fois la transmission tentée, le service met à jour :

- `partnerSyncStatus`
- `partnerRequestId` si disponible
- `lastPartnerSyncAt`

Il est recommandé de ne pas changer trop tôt le `incidentStatus` sur la seule base de l’appel initial, afin de garder une sémantique métier simple.

**Livrable** : persistance cohérente avant et après tentative d’envoi.

---

### 8. Mapper la déclaration locale vers la commande partenaire

Construire la commande interne attendue par le port SOAP, par exemple :

- `MaintenanceRequestCommand`

Le mapping doit reprendre les conventions déjà définies en **P2.042** :

- site
- équipement
- type d’incident
- criticité
- description
- date de signalement

Le `reportedAt` envoyé au partenaire doit être aligné sur l’horodatage métier de déclaration.

**Livrable** : mapping applicatif vers la commande partenaire.

---

### 9. Déclencher l’appel au port partenaire de maintenance

Le service applicatif appelle le contrat interne :

- `PartnerMaintenancePort`

Le but n’est pas de réimplémenter le client SOAP, mais de **réutiliser** le socle déjà construit en **P2.043**.

Le cas nominal doit permettre de récupérer au minimum :

- le `partnerRequestId`
- le premier statut partenaire utile s’il est disponible

**Livrable** : appel sortant intégré au cas d’usage.

---

### 10. Gérer les échecs de transmission initiale

Il faut distinguer deux cas :

#### a. Erreur de validation ou de doublon avant création

Dans ce cas :

- l’incident n’est pas créé ;
- une erreur métier explicite est renvoyée.

#### b. Incident créé mais transmission partenaire échouée

Dans ce cas :

- l’incident local reste créé ;
- `partnerSyncStatus` passe à `FAILED` ;
- le résultat API ne doit pas induire en erreur sur l’existence de l’incident.

Cette règle est essentielle pour préserver la traçabilité métier et éviter les doubles créations.

**Livrable** : politique claire de gestion des erreurs de transmission initiale.

---

### 11. Exposer le endpoint REST de création

Créer le contrôleur REST, par exemple :

- `MaintenanceIncidentController`

Endpoint recommandé :

- `POST /api/v1/maintenance-incidents`

Comportement attendu :

- `201 Created` en cas de création locale réussie ;
- `400 Bad Request` en cas de validation invalide ;
- `409 Conflict` en cas de doublon métier bloquant ;
- pas de fuite de détails techniques dans la réponse.

**Livrable** : endpoint REST de création conforme au contrat du projet.

---

### 12. Intégrer sécurité, audit et corrélation

La déclaration d’incident est une action sensible et doit être traçable.

À intégrer :

- authentification / autorisation existantes ;
- `correlationId` ;
- audit fonctionnel de la création d’incident ;
- logs techniques cohérents côté REST et côté SOAP.

Il est recommandé d’émettre un événement d’audit explicite du type :

- `MAINTENANCE_INCIDENT_DECLARED`

**Livrable** : traçabilité minimale du cas d’usage.

---

### 13. Écrire les tests de service

Tests minimum recommandés :

- création nominale avec transmission réussie ;
- refus sur champ obligatoire manquant ;
- refus sur doublon ouvert ;
- création locale conservée malgré échec de transmission ;
- affectation du bon prestataire dans la première version.

**Livrable** : couverture unitaire du service applicatif.

---

### 14. Écrire les tests web

Tests minimum recommandés :

- `POST` nominal ;
- validation `400` ;
- conflit `409` ;
- format d’erreur conforme au projet ;
- contrôle des rôles autorisés.

**Livrable** : tests contrôleur / contrat HTTP.

---

### 15. Écrire un test d’intégration ciblé du flux de déclaration

Sans viser un scénario de bout en bout trop large, il est utile d’avoir un test qui couvre :

- persistance de l’incident ;
- appel du port partenaire simulé ;
- mise à jour de l’état de synchronisation.

**Livrable** : test d’intégration ciblé sur la tranche verticale.

---

## Ordre conseillé de réalisation

1. Stabiliser le contrat d’entrée
2. Définir la réponse REST
3. Définir la règle de doublon
4. Définir la politique d’affectation prestataire
5. Créer le service applicatif
6. Persister l’incident avec état initial
7. Mapper vers `MaintenanceRequestCommand`
8. Appeler `PartnerMaintenancePort`
9. Gérer l’échec de transmission initiale
10. Exposer le endpoint REST
11. Ajouter audit et corrélation
12. Écrire les tests de service
13. Écrire les tests web
14. Ajouter un test d’intégration ciblé

---

## Structure Java suggérée

```text
azurcarpark-integration
└── src/main/java/com/azurcarpark/demo/integration/
    ├── application/
    │   ├── command/
    │   │   └── CreateMaintenanceIncidentCommand.java
    │   ├── result/
    │   │   └── MaintenanceIncidentDeclarationResult.java
    │   ├── service/
    │   │   └── MaintenanceIncidentDeclarationService.java
    │   └── policy/
    │       └── PartnerAssignmentPolicy.java
    ├── infrastructure/
    │   ├── persistence/
    │   │   ├── MaintenanceIncident.java
    │   │   └── MaintenanceIncidentRepository.java
    │   └── soap/
    │       └── ...
    └── web/
        ├── MaintenanceIncidentController.java
        └── dto/
            ├── CreateMaintenanceIncidentRequest.java
            └── MaintenanceIncidentResponse.java
```

Structure indicative uniquement.

---

## Définition de terminé

La tâche P2.054 est terminée si :

- un agent habilité peut déclarer un incident via l’API ;
- l’incident est persisté avec un identifiant public, un statut initial et un prestataire cible ;
- un doublon ouvert sur le même équipement est détecté et traité selon la règle retenue ;
- la transmission initiale au prestataire est déclenchée via le port partenaire ;
- le résultat initial de cette transmission est conservé dans le modèle ;
- un échec de transmission n’efface pas l’incident déjà créé ;
- les tests couvrent le nominal, le refus métier et l’échec de transmission initiale.

---

## Recommandations de mise en œuvre

- traiter la création locale comme l’effet métier principal ;
- garder le prestataire générique, même si AAM est le premier cas ;
- ne pas coupler le contrôleur aux classes SOAP ;
- éviter de faire dériver P2.054 vers le suivi complet du prestataire ;
- conserver des statuts simples et lisibles ;
- retourner une réponse API qui reflète la création locale réelle, même si la transmission a échoué.

---

## Prochaine étape logique après P2.054

Une fois P2.054 terminé, la suite naturelle pourra être :

- intégrer les **mises à jour de statut** venant du prestataire ;
- exposer la **consultation du suivi d’incident** ;
- préparer ensuite les mécanismes de rejeu, resynchronisation ou reprise sur incident d’intégration.
