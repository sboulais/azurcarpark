# Roadmap P2.042 — Définir le contrat d’intégration partenaire et les mappings SOAP

## Référence backlog

- **Tâche** : P2.042
- **User story associée** : US-18
- **Domaine** : Intégration partenaires
- **Libellé** : Définir le contrat d’intégration partenaire et les mappings SOAP

---

## Travail attendu

Le backlog prévoit explicitement :

- importer ou simuler le **WSDL** partenaire ;
- générer les **artefacts clients** nécessaires ;
- définir les **mappings** entre le modèle métier interne et les messages échangés.

---

## Critères de terminé du backlog

La tâche est terminée si :

- les messages SOAP attendus sont **sérialisables et désérialisables** ;
- les mappings couvrent les **champs obligatoires** et les **erreurs** ;
- la **documentation de mapping** est stockée dans le projet.

---

## Objectif

Mettre en place le **socle contractuel SOAP** de l’application **azurcarpark** afin de disposer :

- d’un premier **contrat partenaire** exploitable ;
- d’un **WSDL de référence** versionné dans le projet ;
- d’artefacts techniques générables de manière reproductible ;
- d’un **modèle d’échange interne** découplé du contrat SOAP ;
- de mappings explicites entre le métier interne et les messages SOAP ;
- d’une base propre pour la suite des travaux de **P2.043** et **P2.044**.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- API REST côté exposition applicative ;
- intégrations partenaires prévues via **SOAP** ;
- module `azurcarpark-integration` dédié aux intégrations ;
- conventions de logs structurés et de corrélation déjà posées ;
- gestion d’erreurs standardisée côté application.

Dans ce contexte, **P2.042** doit rester centrée sur le **contrat** et les **mappings**, sans empiéter sur :

- **P2.043**, qui traitera le client SOAP sécurisé, les timeouts, l’authentification et la gestion runtime des erreurs ;
- **P2.044**, qui traitera l’orchestration applicative et la journalisation métier des échanges.

---

## Périmètre fonctionnel

### Inclus
- définition d’un **premier partenaire de référence** sans fermer la porte à d’autres prestataires ;
- import ou simulation d’un **WSDL** ;
- génération des artefacts SOAP ;
- définition du **modèle d’échange interne** ;
- mapping **interne → SOAP** ;
- mapping **SOAP → interne** ;
- formalisation des **faults SOAP** structurants ;
- tests de sérialisation / désérialisation ;
- documentation de mapping versionnée dans Git.

### Exclu à ce stade
- authentification SOAP ;
- configuration fine des timeouts ;
- retry / circuit breaker ;
- gestion complète des indisponibilités partenaire ;
- orchestration métier du flux ;
- persistance du journal d’échange ;
- exposition d’un service SOAP côté AzurCarPark.

---

## Décision d’architecture recommandée

Pour cette première itération, il est recommandé de s’appuyer sur un **premier prestataire de référence de maintenance des barrières de parking**.

Le prestataire retenu pour cette tâche est :

- **AAM — Azur Access Maintenance**

AAM sert de **partenaire de référence** pour cadrer le premier contrat SOAP. En revanche, le socle défini dans cette tâche ne doit pas être limité à ce seul prestataire : la Régie doit pouvoir faire appel à **d’autres sociétés de maintenance** à l’avenir, avec un modèle d’intégration réutilisable.

Le cas d’usage de référence est le suivant :

> **AzurCarPark déclare une panne de barrière auprès d’AAM et suit l’état de la demande d’intervention, dans une logique réutilisable pour d’autres prestataires futurs.**

Le contrat SOAP de référence peut couvrir au minimum :

- `createMaintenanceRequest`
- `getMaintenanceRequestStatus`

Le socle recommandé repose sur les principes suivants :

- le module `azurcarpark-integration` porte la technique d’intégration SOAP ;
- le métier interne ne dépend pas directement des classes générées depuis le WSDL ;
- un **modèle interne stable** est défini entre le domaine applicatif et le partenaire ;
- les mappings sont explicites, testés et documentés ;
- les faults SOAP sont identifiés dès cette phase, sans encore implémenter toute leur gestion runtime.

---

## Roadmap détaillée

### 1. Définir le partenaire de référence

Stabiliser le premier partenaire cible pour éviter un socle trop abstrait.

Hypothèse recommandée :

- partenaire de référence : **AAM — Azur Access Maintenance** ;
- responsabilité : prise en charge d’interventions techniques sur les barrières ;
- interaction initiale : déclaration d’incident et consultation de statut ;
- contrainte d’architecture : le contrat interne et les mappings doivent rester **généralisables à d’autres prestataires** de maintenance.

**Livrable** : scénario partenaire de référence validé, avec explicitation du caractère multi-prestataires de la cible.

---

### 2. Définir le flux métier minimal à couvrir

Choisir un flux simple, démontrable et suffisamment réaliste.

Flux recommandé pour P2.042 :

- création d’une demande d’intervention ;
- consultation du statut d’intervention.

Exemples de données minimales :

- `parkingSiteCode`
- `barrierCode`
- `incidentType`
- `severity`
- `description`
- `reportedAt`
- `partnerRequestId`
- `status`

**Livrable** : périmètre fonctionnel minimal du contrat SOAP.

---

### 3. Importer ou simuler le WSDL partenaire

Le backlog impose d’importer ou de simuler le contrat partenaire.

Deux options sont possibles :

- utiliser un **WSDL réel** si un contrat existe déjà ;
- créer un **WSDL simulé** cohérent avec le cas d’usage si aucun partenaire n’est encore stabilisé.

Le WSDL doit au minimum couvrir :

- une opération nominale de création ;
- une opération de consultation de statut ;
- un **fault SOAP** représentatif.

**Livrable** : fichier WSDL exploitable et versionné dans le dépôt.

---

### 4. Générer les artefacts SOAP

Mettre en place la génération des classes techniques à partir du WSDL.

Règles recommandées :

- ne pas modifier manuellement le code généré ;
- isoler les classes générées dans un package dédié ;
- documenter la commande ou la configuration de régénération.

**Livrable** : artefacts SOAP générés de manière reproductible.

---

### 5. Définir le modèle d’échange interne

Créer un modèle interne indépendant du contrat SOAP partenaire.

Exemples d’objets internes :

- `MaintenanceRequestCommand`
- `MaintenanceRequestResult`
- `MaintenanceRequestStatusResult`
- `PartnerMaintenanceError`

Le modèle interne doit refléter le besoin applicatif, et non la forme brute du XML partenaire.

**Livrable** : modèle interne d’échange stabilisé.

---

### 6. Définir la frontière interne / SOAP

Structurer clairement la séparation entre :

- le contrat interne AzurCarPark ;
- les artefacts générés depuis le WSDL ;
- les mappers techniques.

Recommandation de structure :

- `api` pour les contrats internes exposés au reste de l’application ;
- `application` pour l’orchestration technique locale au module ;
- `infrastructure.soap.generated` pour les classes générées ;
- `infrastructure.soap.mapper` pour les transformations.

**Livrable** : frontière d’architecture documentée.

---

### 7. Écrire les mappings interne → SOAP

Créer les mappings permettant de transformer le modèle interne en messages SOAP.

Points à traiter :

- champs obligatoires ;
- valeurs par défaut ;
- codes métier ;
- dates et heures ;
- booléens, statuts, identifiants ;
- cohérence avec les contraintes XSD.

**Livrable** : mappers de requête opérationnels.

---

### 8. Écrire les mappings SOAP → interne

Créer les mappings permettant de transformer les réponses SOAP vers le modèle interne.

À couvrir au minimum :

- réponse nominale ;
- statut d’intervention ;
- identifiant partenaire ;
- message de refus ou de rejet ;
- structures de fault exploitables.

**Livrable** : mappers de réponse opérationnels.

---

### 9. Définir les erreurs et faults SOAP structurants

Documenter les fautes SOAP à prendre en compte dans le contrat.

Exemples de catégories possibles :

- requête invalide ;
- équipement inconnu ;
- demande déjà existante ;
- service partenaire indisponible ;
- erreur technique générique.

À ce stade, il faut surtout :

- identifier les faults ;
- documenter leur structure ;
- définir leur traduction vers un modèle interne.

La gestion runtime détaillée sera traitée dans **P2.043**.

**Livrable** : table de mapping des faults SOAP.

---

### 10. Valider la sérialisation et la désérialisation

Écrire des tests garantissant que :

- une requête interne produit un message SOAP valide ;
- une réponse SOAP de référence est désérialisable ;
- un fault SOAP de référence est interprétable ;
- les champs obligatoires sont couverts.

**Livrable** : tests de marshalling / unmarshalling.

---

### 11. Documenter le contrat et les mappings

Créer la documentation technique versionnée dans le dépôt.

Fichiers recommandés :

- `docs/partner-soap-contract.md`
- `docs/partner-soap-mapping.md`

La documentation doit préciser :

- le rôle d’AAM comme premier prestataire de référence ;
- le fait que le socle doit rester compatible avec d’autres prestataires ;
- les opérations SOAP retenues ;
- les structures principales de requête et de réponse ;
- les champs obligatoires ;
- les faults connus ;
- la logique de mapping interne / SOAP ;
- la manière de régénérer les artefacts.

**Livrable** : documentation de mapping stockée dans le projet.

---

## Ordre conseillé de réalisation

1. Définir le partenaire de référence
2. Définir le flux métier minimal
3. Importer ou simuler le WSDL
4. Générer les artefacts SOAP
5. Définir le modèle interne
6. Définir la frontière interne / SOAP
7. Écrire les mappings de requête
8. Écrire les mappings de réponse
9. Définir les faults SOAP
10. Écrire les tests de sérialisation / désérialisation
11. Documenter le contrat et les mappings

---

## Structure Java / ressources suggérée

```text
azurcarpark-integration
└── src/main/java/com/azurcarpark/demo/integration/
    ├── api/
    │   └── PartnerMaintenancePort.java
    ├── application/
    │   ├── command/
    │   │   └── MaintenanceRequestCommand.java
    │   └── result/
    │       ├── MaintenanceRequestResult.java
    │       └── MaintenanceRequestStatusResult.java
    └── infrastructure/
        └── soap/
            ├── generated/
            │   └── ...
            ├── mapper/
            │   ├── MaintenanceSoapRequestMapper.java
            │   └── MaintenanceSoapResponseMapper.java
            └── model/
                └── PartnerMaintenanceFault.java
```

Et côté ressources / documentation :

```text
azurcarpark-integration
└── src/main/resources/
    └── wsdl/
        └── maintenance-partner.wsdl

docs/
├── partner-soap-contract.md
└── partner-soap-mapping.md
```

---

## Définition de terminé

La tâche P2.042 est terminée si :

- un **WSDL de référence** existe dans le projet ;
- les artefacts SOAP sont **générables de façon reproductible** ;
- les messages SOAP attendus sont **sérialisables et désérialisables** ;
- les mappings couvrent les **champs obligatoires** ;
- les mappings couvrent les **cas d’erreur structurants** ;
- la documentation de mapping est présente dans le dépôt ;
- le modèle métier interne reste découplé des classes générées depuis le WSDL.

---

## Recommandations de mise en œuvre

- rester simple et démonstratif ;
- utiliser **AAM** comme premier prestataire de référence ;
- ne pas concevoir le contrat de manière trop spécifique à AAM ;
- ne pas faire dériver P2.042 vers la sécurisation complète du client ;
- ne pas exposer directement les classes générées au reste de l’application ;
- garder les mappings explicites et testés ;
- documenter les hypothèses prises sur le contrat partenaire.

---

## Prochaine étape logique après P2.042

Une fois P2.042 terminée, la suite naturelle pourra être :

- implémenter le **client SOAP sécurisé** avec timeouts, authentification et gestion des erreurs en **P2.043** ;
- brancher ensuite l’**orchestration applicative** et la **journalisation métier** des échanges en **P2.044**.
