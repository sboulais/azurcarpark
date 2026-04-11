# Liste des tâches — AzurCarPark

_Généré à partir de `gitlab_taches_parcs_azur_task_type_updated.csv`._

## Synthèse

- Nombre total de tâches : **56**
- P1 : **34** tâches
- P2 : **20** tâches
- P3 : **2** tâches

## Tâches

## P1.001 — US-20 — Initialiser le squelette Spring Boot modulaire

## Contexte
- Référence backlog : US-20
- Domaine : Socle technique

## Travail attendu
- créer le projet Maven/Gradle avec les modules ou packages structurants : référentiel, abonnements, réservations, finance, intégration, sécurité
- mettre en place les conventions de nommage, les profils d’exécution et la configuration externalisée
- ajouter un pipeline de build local reproductible

## Terminé quand
- le projet démarre en local et exécute un build complet sans erreur
- la structure permet d’isoler les composants métier sans dépendances circulaires
- un README technique minimal décrit les commandes de démarrage et de test

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : aucune

**Type** : Task

## P1.002 — US-20 — Configurer MySQL, Flyway et la stratégie de tests d’intégration

## Contexte
- Référence backlog : US-20
- Domaine : Socle technique

## Travail attendu
- configurer la connexion MySQL pour les profils dev/test
- mettre en place Flyway avec conventions de versionnage
- installer Testcontainers pour exécuter les tests d’intégration sur une base réelle

## Terminé quand
- une migration baseline s’exécute automatiquement
- les tests d’intégration démarrent une base MySQL isolée
- la documentation projet précise comment lancer Flyway et les tests

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-001

**Type** : Task

## P1.003 — US-20 — Mettre en place le modèle d’erreur REST commun

## Contexte
- Référence backlog : US-20
- Domaine : API REST

## Travail attendu
- définir le format standard des réponses d’erreur pour validations, conflits, accès refusés et erreurs techniques
- gérer les exceptions métier et techniques via un handler global
- normaliser les codes HTTP et les messages techniques journalisés

## Terminé quand
- chaque erreur fonctionnelle renvoie un code HTTP cohérent et un payload stable
- les validations exposent la liste des champs en anomalie
- des tests d’intégration couvrent au minimum 400, 401, 403, 404, 409 et 500

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-001

**Type** : Task

## P1.004 — US-21 — Configurer l’authentification et le socle d’autorisation

## Contexte
- Référence backlog : US-21
- Domaine : Sécurité

## Travail attendu
- mettre en place Spring Security pour sécuriser l’API
- définir un modèle de rôles applicatifs de base pour gestionnaire, agent financier, administrateur et intégration
- protéger par défaut tous les endpoints hors santé technique

## Terminé quand
- les endpoints métiers exigent une authentification
- les rôles sont pris en compte dans les règles d’accès
- des tests automatisés démontrent les cas autorisés et refusés

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-001, DEV-003

**Type** : Task

## P1.005 — US-21 — Mettre en place le socle d’audit technique et fonctionnel

## Contexte
- Référence backlog : US-21
- Domaine : Audit

## Travail attendu
- définir les champs d’audit communs sur les entités principales
- journaliser les opérations sensibles : création, modification de statut, émission financière, rejeu de flux
- corréler les logs techniques et fonctionnels avec un identifiant de requête

## Terminé quand
- les entités critiques portent created_at, updated_at, created_by et updated_by
- une opération métier sensible génère une trace exploitable
- les tests valident la persistance ou l’émission des événements d’audit

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-001, DEV-004

**Type** : Task

## P1.006 — US-20 — Configurer OpenAPI et les conventions de contrat REST

## Contexte
- Référence backlog : US-20
- Domaine : Documentation API

## Travail attendu
- activer la génération OpenAPI
- définir les conventions de pagination, tri, filtrage, identifiants publics et versionnement
- documenter les schémas de requête et de réponse de base

## Terminé quand
- une spécification OpenAPI est générée au démarrage
- les conventions communes sont visibles dans la documentation
- au moins un endpoint d’exemple est documenté de bout en bout

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-001, DEV-003

**Type** : Task

## P1.007 — US-20 — Mettre en place les endpoints de santé, logs structurés et métriques

## Contexte
- Référence backlog : US-20
- Domaine : Exploitation

## Travail attendu
- activer les endpoints Actuator utiles à l’exploitation
- standardiser les logs structurés pour les appels REST et SOAP
- exposer des métriques techniques minimales pour le suivi de l’application

## Terminé quand
- les endpoints de santé distinguent l’état applicatif et l’état de la base
- les logs portent un identifiant de corrélation
- les métriques applicatives de base sont visibles en local

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-001

**Type** : Task

## P1.008 — US-01 — Créer la migration Flyway et le modèle JPA du site de parking

## Contexte
- Référence backlog : US-01
- Domaine : Référentiel

## Travail attendu
- créer la table du site de parking avec code, libellé, statut et champs d’audit
- poser les contraintes d’unicité sur le code site
- créer l’entité JPA et le repository correspondant

## Règles de gestion à couvrir
- le code du site est unique dans tout le référentiel
- la suppression physique n’est pas autorisée une fois le site référencé

## Terminé quand
- la migration s’exécute sans erreur sur MySQL
- l’unicité du code site est garantie en base
- le repository permet les opérations de lecture et d’écriture attendues

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-002, DEV-005

**Type** : Task

## P1.009 — US-01 — Implémenter le cas d’usage de création et de désactivation d’un site

## Contexte
- Référence backlog : US-01
- Domaine : Référentiel

## Travail attendu
- implémenter le service métier de création de site avec validations des champs obligatoires
- implémenter la désactivation logique d’un site au lieu d’une suppression physique
- exposer les endpoints REST de création, consultation et désactivation

## Terminé quand
- un site complet est créé et consultable via l’API
- la création d’un doublon renvoie un conflit métier
- la désactivation conserve l’historique et interdit la suppression physique

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-003, DEV-008, DEV-006

**Type** : Task

## P1.010 — US-02 — Créer le modèle de données des zones et des capacités

## Contexte
- Référence backlog : US-02
- Domaine : Référentiel

## Travail attendu
- créer les tables zone et capacité rattachées à un site
- poser la contrainte d’unicité du code de zone par site
- prévoir les champs nécessaires au calcul de stock exploitable

## Règles de gestion à couvrir
- le code de zone est unique à l’intérieur d’un site
- la capacité ne peut pas devenir incohérente avec les allocations confirmées

## Terminé quand
- les migrations créent le schéma sans ambiguïté
- une zone ne peut pas être dupliquée dans le même site
- les relations JPA site/zone sont testées

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-008

**Type** : Task

## P1.011 — US-02 — Implémenter la gestion des zones et des capacités d’un site

## Contexte
- Référence backlog : US-02
- Domaine : Référentiel

## Travail attendu
- implémenter les cas d’usage d’ajout et de mise à jour de zone
- bloquer les réductions de capacité incompatibles avec les allocations existantes
- exposer les endpoints REST de gestion des zones

## Terminé quand
- une zone peut être ajoutée avec une capacité valide
- une tentative de réduction en dessous des engagements confirmés est refusée
- des tests d’intégration couvrent création, modification et rejet

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-010, DEV-009

**Type** : Task

## P1.012 — US-03 — Créer le modèle de données des horaires d’ouverture et exceptions

## Contexte
- Référence backlog : US-03
- Domaine : Référentiel

## Travail attendu
- créer les tables d’horaires standards et d’exceptions
- prévoir la notion de priorité des règles et le fuseau horaire du site
- créer les repositories nécessaires aux recherches temporelles

## Règles de gestion à couvrir
- une règle exceptionnelle est prioritaire sur une règle récurrente
- une seule version active d’horaire est autorisée sur un même périmètre

## Terminé quand
- les plages horaires et exceptions sont persistées
- le schéma permet de distinguer les règles récurrentes et exceptionnelles
- des tests vérifient les cas de chevauchement de données

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-008

**Type** : Task

## P1.013 — US-03 — Implémenter le moteur de calcul des ouvertures et fermetures

## Contexte
- Référence backlog : US-03
- Domaine : Référentiel

## Travail attendu
- implémenter la résolution d’un créneau selon horaire standard, exceptions et fuseau du site
- détecter les conflits de règles à la saisie
- exposer les services réutilisables par la disponibilité et la réservation

## Terminé quand
- un créneau hors horaires est renvoyé comme indisponible
- une exception de fermeture prime sur l’horaire standard
- les tests couvrent les chevauchements et le changement d’heure

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-012

**Type** : Task

## P1.014 — US-04 — Créer le modèle de données des grilles tarifaires et de leur versionnement

## Contexte
- Référence backlog : US-04
- Domaine : Tarification

## Travail attendu
- créer les tables de règles tarifaires, périodes d’effet et critères d’application
- prévoir le ciblage par site, profil d’abonné, catégorie d’offre et type d’opération
- poser les contraintes de cohérence temporelle minimales

## Terminé quand
- le schéma permet plusieurs versions de tarifs dans le temps
- une règle peut être rattachée à un site ou à un périmètre défini
- les repositories permettent la recherche des tarifs applicables

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-008, DEV-016

**Type** : Task

## P1.015 — US-04 — Implémenter le moteur de sélection du tarif applicable

## Contexte
- Référence backlog : US-04
- Domaine : Tarification

## Travail attendu
- implémenter la résolution du tarif selon date, profil, site et type d’offre
- gérer la priorité entre plusieurs règles applicables
- fournir un service réutilisable par les abonnements et la facturation

## Terminé quand
- pour une date donnée, le tarif retenu est déterministe et traçable
- une absence de tarif applicable est signalée explicitement
- des tests couvrent les changements de version tarifaire

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-014, DEV-013

**Type** : Task

## P1.016 — US-05 — Créer le modèle de données des abonnés

## Contexte
- Référence backlog : US-05
- Domaine : Abonnés

## Travail attendu
- créer la table abonné avec identité, catégorie, coordonnées et statut
- prévoir les contraintes d’unicité utiles pour les identifiants externes ou métier
- créer l’entité JPA et les recherches principales

## Terminé quand
- un abonné peut être persisté avec ses attributs obligatoires
- le modèle distingue les catégories particulier, professionnel et institutionnel
- les champs d’audit sont alimentés

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-002, DEV-005

**Type** : Task

## P1.017 — US-05 — Implémenter la création et la mise à jour d’une fiche abonné

## Contexte
- Référence backlog : US-05
- Domaine : Abonnés

## Travail attendu
- implémenter les validations métier de création et modification
- gérer les cas de mise à jour partielle sans perte d’historique utile
- exposer les endpoints REST de création, consultation et mise à jour

## Terminé quand
- une fiche abonné complète est créée puis modifiée via l’API
- les champs invalides ou absents sont rejetés explicitement
- les modifications sont traçables pour audit

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-016, DEV-003

**Type** : Task

## P1.018 — US-06 — Créer le modèle de données des plans d’abonnement et contrats

## Contexte
- Référence backlog : US-06
- Domaine : Abonnements

## Travail attendu
- créer les tables plan d’abonnement, contrat, rattachement site et historique simple
- prévoir les dates d’effet, échéances et statuts
- créer les repositories nécessaires à la souscription

## Terminé quand
- un contrat d’abonnement peut être rattaché à un abonné et à un site
- les dates d’effet et statuts sont persistés
- le schéma supporte le renouvellement et la suspension

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-016, DEV-008

**Type** : Task

## P1.019 — US-06 — Implémenter le cas d’usage de souscription d’un abonnement

## Contexte
- Référence backlog : US-06
- Domaine : Abonnements

## Travail attendu
- vérifier l’existence et l’éligibilité de l’abonné, du site et du plan
- calculer la date de début, l’échéance et le prorata initial si nécessaire
- créer le contrat et journaliser l’opération

## Terminé quand
- une souscription valide crée un contrat actif ou planifié
- le prorata initial est calculé selon les règles retenues
- les tests couvrent les cas de refus sur données incohérentes

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-018, DEV-015

**Type** : Task

## P1.022 — US-08 — Créer le modèle des transitions de statut et de l’historique d’abonnement

## Contexte
- Référence backlog : US-08
- Domaine : Abonnements

## Travail attendu
- créer la table d’historique des statuts de contrat
- définir les transitions autorisées entre actif, suspendu, résilié et réactivé
- prévoir l’horodatage et l’utilisateur initiateur

## Terminé quand
- chaque changement de statut produit un historique
- les transitions non autorisées sont détectées
- le modèle est réutilisable par tous les cas d’usage de statut

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-018, DEV-005

**Type** : Task

## P1.023 — US-08 — Implémenter les cas d’usage suspendre, résilier et réactiver un abonnement

## Contexte
- Référence backlog : US-08
- Domaine : Abonnements

## Travail attendu
- implémenter les règles de transition et de dates d’effet
- bloquer les opérations incompatibles avec l’état courant du contrat
- exposer les endpoints REST de changement de statut

## Terminé quand
- une suspension, une résiliation et une réactivation valides mettent à jour le contrat
- une transition interdite renvoie un conflit métier
- les tests couvrent les statuts successifs et l’audit produit

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-022, DEV-003

**Type** : Task

## P1.024 — US-09 — Implémenter le service de consultation de disponibilité

## Contexte
- Référence backlog : US-09
- Domaine : Réservations

## Travail attendu
- croiser les capacités, les horaires, les exceptions, les abonnements et les réservations existantes
- calculer le stock restant pour un site, une zone et un créneau
- retourner un résultat déterministe et traçable

## Terminé quand
- le stock disponible tient compte des fermetures et des engagements confirmés
- le calcul ne renvoie jamais une disponibilité négative
- des tests couvrent les cas limites de capacité et de fermeture

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-011, DEV-013, DEV-023

**Type** : Task

## P1.025 — US-09 — Exposer l’API REST de consultation des disponibilités

## Contexte
- Référence backlog : US-09
- Domaine : Réservations

## Travail attendu
- définir le contrat REST de recherche par site, zone, date et plage horaire
- valider les paramètres d’entrée et les formats de date
- documenter l’endpoint dans OpenAPI

## Terminé quand
- une requête valide renvoie une disponibilité exploitable
- une requête invalide renvoie une erreur de validation normalisée
- l’endpoint est documenté et couvert par des tests d’intégration

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-024, DEV-006

**Type** : Task

## P1.026 — US-10 — Créer le modèle de données des réservations et de leurs statuts

## Contexte
- Référence backlog : US-10
- Domaine : Réservations

## Travail attendu
- créer les tables réservation, créneau, statut et lien avec site/zone/abonné
- prévoir les champs nécessaires au contrôle d’anti-surbooking
- créer les index utiles aux recherches par créneau

## Terminé quand
- une réservation peut être persistée avec ses métadonnées principales
- les statuts initiaux et terminaux sont modélisés
- les recherches par site et période sont performantes au niveau du schéma

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-010, DEV-016

**Type** : Task

## P1.027 — US-10 — Implémenter le cas d’usage de création de réservation

## Contexte
- Référence backlog : US-10
- Domaine : Réservations

## Travail attendu
- vérifier la disponibilité au moment de la commande
- créer la réservation dans une transaction protégeant contre le surbooking
- journaliser l’opération et retourner l’identifiant public de réservation

## Terminé quand
- une réservation valide est confirmée avec un identifiant public
- une réservation concurrente au-delà de la capacité est refusée
- des tests de concurrence ou de verrouillage couvrent le cas de surbooking

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-024, DEV-026

**Type** : Task

## P1.030 — US-12 — Créer le modèle de calcul des montants facturables

## Contexte
- Référence backlog : US-12
- Domaine : Finance

## Travail attendu
- définir la structure des éléments facturables pour abonnements et réservations
- prévoir le détail des composantes de prix, remises éventuelles et taxes
- lier le calcul aux règles tarifaires applicables

## Terminé quand
- un montant facturable peut être reconstruit de manière détaillée
- le modèle permet de distinguer la source abonnement ou réservation
- la traçabilité du tarif utilisé est conservée

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-014, DEV-018, DEV-026

**Type** : Task

## P1.031 — US-12 — Implémenter le service de calcul des montants facturables

## Contexte
- Référence backlog : US-12
- Domaine : Finance

## Travail attendu
- calculer le montant dû à partir du tarif applicable et des paramètres métier
- retourner le détail des lignes de calcul pour audit
- gérer les arrondis et cas d’absence de tarif

## Terminé quand
- un montant attendu est produit pour un abonnement et pour une réservation
- les arrondis sont cohérents et stables
- des tests automatisés couvrent les scénarios nominaux et les erreurs

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-030, DEV-015

**Type** : Task

## P1.032 — US-13 — Créer le modèle de données des factures et lignes de facturation

## Contexte
- Référence backlog : US-13
- Domaine : Finance

## Travail attendu
- créer les tables facture, ligne de facture, référence externe et statut d’émission
- prévoir la numérotation technique et la relation avec les opérations facturées
- créer les index pour consultation par période et par client

## Terminé quand
- une facture et ses lignes peuvent être persistées
- une opération facturée peut être reliée à sa facture
- le schéma supporte l’historique de statut d’émission

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-030

**Type** : Task

## P1.033 — US-13 — Implémenter le cas d’usage d’émission d’une facture

## Contexte
- Référence backlog : US-13
- Domaine : Finance

## Travail attendu
- générer la facture à partir des montants calculés
- empêcher l’émission multiple d’une même opération facturable
- exposer un endpoint REST d’émission et de consultation

## Terminé quand
- une opération éligible génère une facture unique
- une seconde émission sur le même périmètre est refusée
- des tests d’intégration couvrent la création et le doublon

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-031, DEV-032

**Type** : Task

## P1.047 — US-22 — Définir les contrats REST des domaines référentiel, abonnements, réservations et finance

## Contexte
- Référence backlog : US-22
- Domaine : API REST

## Travail attendu
- formaliser les ressources, payloads et codes de retour des principaux cas d’usage
- définir les DTO d’entrée et de sortie sans exposer les clés techniques internes
- aligner les noms, conventions et routes sur le standard du projet

## Terminé quand
- les contrats des principaux endpoints sont stabilisés
- les identifiants publics sont utilisés dans les réponses externes
- la documentation OpenAPI couvre les ressources principales

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-006, DEV-009, DEV-017, DEV-027, DEV-033

**Type** : Task

## P1.048 — US-22 — Implémenter le versionnement, la pagination et le filtrage standard des APIs

## Contexte
- Référence backlog : US-22
- Domaine : API REST

## Travail attendu
- mettre en place la stratégie de versionnement d’URL ou d’en-tête retenue
- ajouter la pagination et le tri sur les listes métier pertinentes
- normaliser les filtres communs par site, période et statut

## Terminé quand
- les endpoints de liste paginent de manière cohérente
- la version d’API est visible et stable
- les tests couvrent le tri, la pagination et les filtres nominaux

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-047, DEV-003

**Type** : Task

## P1.049 — US-22 — Sécuriser les endpoints REST par rôle et par périmètre fonctionnel

## Contexte
- Référence backlog : US-22
- Domaine : Sécurité

## Travail attendu
- appliquer les autorisations fines sur les opérations de lecture et d’écriture
- restreindre les endpoints d’administration technique et de finance
- vérifier la cohérence des droits entre contrôleurs et services

## Terminé quand
- un utilisateur non autorisé ne peut pas invoquer une opération protégée
- les rôles métier correspondent aux usages attendus
- les tests automatisés couvrent les accès autorisés et refusés

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-004, DEV-047

**Type** : Task

## P1.050 — US-23 — Créer le modèle RBAC des rôles, permissions et affectations

## Contexte
- Référence backlog : US-23
- Domaine : Sécurité

## Travail attendu
- créer les tables et entités nécessaires à la gestion des rôles et permissions
- prévoir l’affectation d’un utilisateur à un ou plusieurs rôles
- exposer les services de lecture nécessaires à la couche sécurité

## Terminé quand
- les rôles applicatifs peuvent être persistés et lus
- les permissions couvrent les domaines sensibles
- le modèle supporte l’évolution des rôles sans refonte majeure

## Priorisation
- Priorité : P1
- Charge indicative : 0,5 j
- Dépendances : DEV-004

**Type** : Task

## P1.052 — US-22 — Exécuter la recette technique de bout en bout et clôturer la démonstration

## Contexte
- Référence backlog : US-22
- Domaine : Qualité

## Travail attendu
- assembler un scénario de démonstration couvrant création de site, abonnement, réservation, facturation, reporting et intégration
- vérifier que chaque endpoint, règle métier critique et journalisation attendue fonctionne sur la base de démonstration
- corriger les écarts bloquants avant clôture du lot

## Terminé quand
- le scénario nominal complet s’exécute sans erreur bloquante
- les tests automatisés passent sur la branche d’intégration
- la checklist de démonstration et les jeux de données sont versionnés

## Priorisation
- Priorité : P1
- Charge indicative : 1 j
- Dépendances : DEV-009, DEV-017, DEV-027, DEV-033, DEV-039, DEV-044, DEV-049, DEV-051

**Type** : Task

## P2.020 — US-07 — Créer le service de préparation au renouvellement des abonnements

## Contexte
- Référence backlog : US-07
- Domaine : Abonnements

## Travail attendu
- identifier les contrats arrivant à échéance
- déterminer le tarif et la nouvelle période de validité
- préparer les événements de renouvellement pour traitement unitaire ou batch

## Terminé quand
- la liste des contrats renouvelables est correcte pour une date donnée
- les contrats non renouvelables sont explicitement exclus
- des tests couvrent les fins de mois et changements de période

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-018, DEV-015

**Type** : Task

## P2.021 — US-07 — Implémenter le cas d’usage de renouvellement manuel ou automatique

## Contexte
- Référence backlog : US-07
- Domaine : Abonnements

## Travail attendu
- créer le nouveau terme de contrat ou mettre à jour le contrat selon la stratégie retenue
- empêcher le double renouvellement sur une même période
- journaliser le résultat et les motifs de rejet

## Terminé quand
- un contrat éligible est renouvelé une seule fois par période
- un contrat inéligible ne peut pas être renouvelé
- des tests d’intégration couvrent le renouvellement réussi et les doublons

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-020, DEV-005

**Type** : Task

## P2.028 — US-11 — Implémenter le cas d’usage de modification d’une réservation

## Contexte
- Référence backlog : US-11
- Domaine : Réservations

## Travail attendu
- autoriser la modification des attributs permis par la politique métier
- rejouer le contrôle de disponibilité sur le nouveau créneau
- historiser la version précédente de la réservation

## Terminé quand
- une modification valide met à jour la réservation sans perdre la trace antérieure
- une modification impossible est rejetée explicitement
- les tests couvrent la réallocation vers un créneau saturé

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-027

**Type** : Task

## P2.029 — US-11 — Implémenter l’annulation et l’historique des réservations

## Contexte
- Référence backlog : US-11
- Domaine : Réservations

## Travail attendu
- définir la politique d’annulation et les statuts associés
- libérer la capacité lorsque l’annulation devient effective
- exposer les endpoints REST de modification et d’annulation

## Terminé quand
- une annulation valide change le statut et restaure la capacité disponible
- l’historique des changements est consultable techniquement
- les tests couvrent le refus d’annulation hors politique autorisée

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-026, DEV-027

**Type** : Task

## P2.034 — US-14 — Créer le modèle de données des paiements et statuts financiers

## Contexte
- Référence backlog : US-14
- Domaine : Finance

## Travail attendu
- créer la table de paiement ou d’événement financier
- modéliser les statuts émis, payé, en attente, annulé et rejeté
- prévoir les références de rapprochement externes

## Terminé quand
- les statuts financiers sont persistés séparément ou de manière historisée
- une facture peut recevoir plusieurs événements financiers si nécessaire
- les transitions futures sont supportées par le schéma

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-032

**Type** : Task

## P2.035 — US-14 — Implémenter les transitions de statuts financiers et leur audit

## Contexte
- Référence backlog : US-14
- Domaine : Finance

## Travail attendu
- implémenter les règles de passage entre statuts financiers
- bloquer les transitions interdites ou incohérentes
- journaliser chaque changement avec motif et utilisateur

## Terminé quand
- un statut financier valide est mis à jour et historisé
- une transition interdite retourne un conflit métier
- les tests couvrent au minimum payé, rejeté et annulé

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-034, DEV-005

**Type** : Task

## P2.036 — US-15 — Implémenter l’export comptable des données financières

## Contexte
- Référence backlog : US-15
- Domaine : Finance

## Travail attendu
- définir le format d’export comptable de démonstration
- extraire les factures et événements financiers selon une période
- générer un fichier d’export traçable et réexploitable

## Terminé quand
- un export sur période est produit dans un format stable
- chaque ligne exportée est reliée à un objet métier identifiable
- les tests couvrent l’exhaustivité des données exportées

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-033, DEV-035

**Type** : Task

## P2.037 — US-15 — Implémenter l’export de la piste d’audit

## Contexte
- Référence backlog : US-15
- Domaine : Audit

## Travail attendu
- extraire les opérations sensibles sur un périmètre donné
- inclure les données minimales d’audit : qui, quoi, quand, résultat
- prévoir un endpoint ou un batch de génération d’export

## Terminé quand
- l’export restitue les événements d’audit attendus
- le format est exploitable par la MOA et la DSI
- des tests vérifient la présence des événements critiques

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-005, DEV-035

**Type** : Task

## P2.038 — US-16 — Créer les requêtes et vues de pilotage pour abonnés et occupation

## Contexte
- Référence backlog : US-16
- Domaine : Reporting

## Travail attendu
- définir les agrégats nécessaires par site, période, type d’abonné et plage horaire
- implémenter les vues SQL ou requêtes optimisées pour la démonstration
- valider la cohérence des agrégats avec les données sources

## Terminé quand
- les indicateurs clés sont calculables sur la période demandée
- les requêtes produisent des résultats cohérents sur jeu d’essai
- la performance reste acceptable sur les volumes de démonstration

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-021, DEV-029, DEV-033

**Type** : Task

## P2.039 — US-16 — Exposer l’API REST de consultation des indicateurs

## Contexte
- Référence backlog : US-16
- Domaine : Reporting

## Travail attendu
- définir les endpoints de KPI avec filtres par site et période
- retourner un modèle de réponse stable pour les indicateurs d’abonnés et d’occupation
- documenter les endpoints dans OpenAPI

## Terminé quand
- les indicateurs sont consultables par API
- les filtres invalides renvoient une erreur normalisée
- des tests d’intégration valident au moins un scénario par indicateur

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-038, DEV-006

**Type** : Task

## P2.042 — US-20 — Définir le contrat d’intégration partenaire et les mappings SOAP

## Contexte
- Référence backlog : US-20
- Domaine : Intégration partenaires

## Travail attendu
- importer ou simuler le WSDL partenaire
- générer les artefacts clients nécessaires
- définir les mappings entre le modèle métier interne et les messages échangés

## Terminé quand
- les messages SOAP attendus sont sérialisables et désérialisables
- les mappings couvrent les champs obligatoires et les erreurs
- la documentation de mapping est stockée dans le projet

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-001

**Type** : Task

## P2.043 — US-20 — Implémenter le client SOAP sécurisé avec gestion des erreurs

## Contexte
- Référence backlog : US-20
- Domaine : Intégration partenaires

## Travail attendu
- configurer le client SOAP avec timeouts, authentification et journalisation
- gérer les erreurs techniques, rejets fonctionnels et indisponibilités partenaire
- normaliser le résultat du flux pour le domaine métier

## Terminé quand
- un appel SOAP nominal fonctionne sur un stub ou mock
- les timeouts et fautes SOAP sont transformés en erreurs gérées
- les logs permettent de tracer la requête et la réponse sans exposer de secret

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-042, DEV-004, DEV-007

**Type** : Task

## P2.044 — US-20 — Orchestrer les flux partenaires et leur journalisation métier

## Contexte
- Référence backlog : US-20
- Domaine : Intégration partenaires

## Travail attendu
- implémenter le service applicatif qui déclenche l’appel SOAP au bon moment
- persister un journal d’échange avec statut, date, corrélation et charge utile utile
- retourner un statut métier exploitable par l’application

## Terminé quand
- chaque flux sortant ou entrant laisse une trace consultable
- un flux réussi et un flux en erreur sont distingués clairement
- des tests d’intégration couvrent le chemin nominal et l’erreur partenaire

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-043, DEV-005

**Type** : Task

## P2.045 — US-21 — Implémenter le cas d’usage de rejeu contrôlé d’un flux en erreur

## Contexte
- Référence backlog : US-21
- Domaine : Intégration partenaires

## Travail attendu
- autoriser le rejeu uniquement pour les statuts et profils habilités
- reconstruire le message à partir du journal d’échange
- enregistrer le résultat du rejeu sans écraser l’historique initial

## Terminé quand
- un flux en erreur peut être rejoué de façon sécurisée
- un flux non rejouable est explicitement refusé
- l’historique distingue l’appel initial et le rejeu

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-044, DEV-050

**Type** : Task

## P2.046 — US-21 — Exposer l’API d’administration technique des flux et rejouages

## Contexte
- Référence backlog : US-21
- Domaine : Intégration partenaires

## Travail attendu
- créer les endpoints REST de consultation des flux et de déclenchement du rejeu
- filtrer par partenaire, statut et période
- documenter l’API et protéger les endpoints par rôle

## Terminé quand
- les flux peuvent être recherchés par critères techniques
- le rejeu n’est possible que pour un rôle habilité
- les tests d’intégration couvrent la sécurité et le chemin de rejeu

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-045, DEV-006

**Type** : Task

## P2.051 — US-23 — Exposer l’API de consultation du journal d’audit

## Contexte
- Référence backlog : US-23
- Domaine : Audit

## Travail attendu
- définir l’endpoint de consultation des traces d’audit avec filtres par période, acteur et type d’événement
- retourner un modèle de réponse stable à destination de l’exploitation
- protéger cet endpoint par rôle d’administration ou de conformité

## Terminé quand
- les événements d’audit peuvent être recherchés par critères
- les données renvoyées sont suffisantes pour investiguer un incident
- les tests couvrent les droits d’accès et la pagination

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-005, DEV-050

**Type** : Task

## P2.053 — US-18 — Créer le modèle de données des incidents d’équipement et du suivi prestataire

## Contexte
- Référence backlog : US-18
- Domaine : Exploitation opérationnelle et maintenance

## Travail attendu
- créer le modèle de données des incidents d’équipement avec identifiant unique, statut initial, criticité, déclarant et horodatage
- prévoir le rattachement minimal au site, à l’équipement concerné et au prestataire cible sans limiter le modèle à AAM
- stocker les informations de transmission et l’identifiant de suivi partenaire lorsqu’ils existent

## Règles de gestion à couvrir
- une déclaration d’incident doit être rattachée à un site, un équipement, un type d’incident, un niveau de criticité et un déclarant
- le modèle ne doit pas être limité à un seul prestataire de maintenance
- toute déclaration doit rester traçable, même en cas d’échec de transmission initiale

## Terminé quand
- un incident peut être persisté avec un identifiant unique et un statut initial explicite
- le schéma permet de conserver le lien entre incident interne, prestataire ciblé et identifiant partenaire éventuel
- des tests couvrent la persistance nominale et les contraintes obligatoires

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-009, DEV-042

**Type** : Task

## P2.054 — US-18 — Implémenter la déclaration d’incident et sa transmission au prestataire de maintenance

## Contexte
- Référence backlog : US-18
- Domaine : Exploitation opérationnelle et maintenance

## Travail attendu
- implémenter le cas d’usage de déclaration d’incident avec validations des champs obligatoires et détection de doublon ouvert sur un même équipement
- appliquer la règle d’affectation du prestataire cible en gardant AAM comme premier prestataire de référence sans enfermer le modèle
- exposer l’API REST de création d’incident et déclencher l’appel au port partenaire de maintenance

## Terminé quand
- un incident valide est créé avec un identifiant unique, un statut initial et une trace de transmission
- une tentative de déclaration incohérente ou en doublon est refusée avec une erreur exploitable
- les tests couvrent la création nominale, le refus métier et le cas d’échec de transmission initiale

## Priorisation
- Priorité : P2
- Charge indicative : 1 j
- Dépendances : DEV-053, DEV-043, DEV-044, DEV-006

**Type** : Task

## P2.055 — US-19 — Implémenter la mise à jour du statut d’un incident depuis un prestataire

## Contexte
- Référence backlog : US-19
- Domaine : Exploitation opérationnelle et maintenance

## Travail attendu
- intégrer le retour de statut partenaire pour mettre à jour le suivi d’un incident déclaré
- historiser les changements d’état, l’horodatage et les informations utiles de résolution ou de rejet
- conserver le lien entre l’identifiant interne d’incident et l’identifiant éventuel du prestataire

## Règles de gestion à couvrir
- le suivi doit distinguer au minimum déclaration, prise en compte, intervention en cours, résolu et rejeté ou impossible
- la consultation du suivi doit rester indépendante du prestataire effectivement sélectionné
- aucune absence d’information de suivi ne doit produire une erreur trompeuse pour l’agent

## Terminé quand
- une évolution d’état partenaire met à jour le suivi de l’incident sans perdre l’historique
- un incident sans retour partenaire reste consultable avec un état explicite
- des tests couvrent le mapping des statuts nominaux et des rejets

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-054, DEV-043, DEV-044

**Type** : Task

## P2.056 — US-19 — Exposer l’API REST de consultation du suivi d’incident de maintenance

## Contexte
- Référence backlog : US-19
- Domaine : Exploitation opérationnelle et maintenance

## Travail attendu
- créer l’endpoint REST de consultation du dossier d’incident et de son statut de traitement
- retourner un modèle de réponse stable incluant le statut courant, l’identifiant partenaire éventuel et l’historique minimal utile
- protéger l’accès à la consultation selon les rôles d’exploitation autorisés

## Terminé quand
- un agent habilité peut consulter le statut courant d’un incident et ses principales mises à jour
- un incident sans information de suivi renvoie un état explicite et non une erreur trompeuse
- les tests couvrent le chemin nominal, le non trouvé et les droits d’accès

## Priorisation
- Priorité : P2
- Charge indicative : 0,5 j
- Dépendances : DEV-055, DEV-006, DEV-049

**Type** : Task

## P3.040 — US-17 — Implémenter la génération d’états statistiques exportables

## Contexte
- Référence backlog : US-17
- Domaine : Reporting

## Travail attendu
- définir les formats d’export de démonstration CSV et JSON
- générer les états statistiques à partir des agrégats de reporting
- prévoir le nommage et la traçabilité des fichiers générés

## Terminé quand
- un export statistique peut être produit pour une période donnée
- les données exportées correspondent aux indicateurs calculés
- les tests vérifient le contenu et le format du fichier

## Priorisation
- Priorité : P3
- Charge indicative : 0,5 j
- Dépendances : DEV-038

**Type** : Task

## P3.041 — US-17 — Mettre en place le batch et l’archivage des exports statistiques

## Contexte
- Référence backlog : US-17
- Domaine : Reporting

## Travail attendu
- planifier la génération sur un déclenchement technique simple
- stocker l’export dans un répertoire ou un bucket simulé
- journaliser le succès ou l’échec de chaque génération

## Terminé quand
- le batch peut être lancé à la demande dans l’environnement de démonstration
- un export généré est archivé et référencé
- les logs permettent d’identifier un échec de génération

## Priorisation
- Priorité : P3
- Charge indicative : 0,5 j
- Dépendances : DEV-040, DEV-007

**Type** : Task
