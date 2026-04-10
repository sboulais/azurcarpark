# Backlog détaillé de récits utilisateurs

**Régie Parcs d’Azur - déclinaison Scrum pour démonstration**  
À partir du document d’analyse des exigences et des récits de haut niveau

## Objet du document

Ce document transforme les récits de haut niveau en récits plus petits, orientés valeur et prêts à être raffinés dans un backlog Scrum. Chaque récit comporte une formulation en « Étant donné / quand / alors », des critères d’acceptation, des règles de gestion détaillées et des éléments de priorisation.

**Version de travail - démonstration - mars 2026**

## 1. Principes de rédaction retenus

- Les récits sont formulés comme des incréments de valeur métier, conformément à une logique Scrum de backlog produit.
- Le découpage privilégie des tranches fonctionnelles verticales, directement démontrables, plutôt que des tâches purement techniques.
- Les contraintes non fonctionnelles transverses - Java, Spring, MySQL, AWS, sécurité, disponibilité, observabilité - restent traitées comme contraintes de backlog et non comme récits utilisateurs autonomes.
- La priorisation proposée est indicative : elle sert à structurer une démonstration et devra être confirmée par le Product Owner.

## 2. Référentiel de priorisation

| Niveau | Lot cible | Intention | Usage recommandé |
|---|---|---|---|
| P1 | MVP | Indispensable | À démontrer en priorité pour couvrir le cœur métier et les interfaces structurantes. |
| P2 | V1.1 | Important | À ajouter après stabilisation du socle transactionnel et financier. |
| P3 | V1.2 | Différable | À planifier après les besoins centraux, sans remise en cause du socle. |

## 3. Vue synthétique du backlog détaillé

| ID | Épic | Récit détaillé | Prio | Lot | Taille |
|---|---|---|---|---|---|
| US-01 | Référentiel | Créer un site de parking | P1 | MVP | S |
| US-02 | Référentiel | Paramétrer les zones et capacités d’un site | P1 | MVP | S |
| US-03 | Référentiel | Configurer les horaires d’ouverture et exceptions | P1 | MVP | S |
| US-04 | Référentiel | Définir les grilles tarifaires et règles d’application | P1 | MVP | M |
| US-05 | Abonnés | Créer ou mettre à jour une fiche abonné | P1 | MVP | S |
| US-06 | Abonnements | Souscrire un abonnement | P1 | MVP | M |
| US-07 | Abonnements | Renouveler un abonnement | P1 | MVP | S |
| US-08 | Abonnements | Suspendre, résilier ou réactiver un abonnement | P1 | MVP | M |
| US-09 | Réservations | Consulter les disponibilités | P1 | MVP | S |
| US-10 | Réservations | Créer une réservation | P1 | MVP | M |
| US-11 | Réservations | Modifier ou annuler une réservation | P1 | MVP | M |
| US-12 | Finance | Calculer les montants facturables | P1 | MVP | M |
| US-13 | Finance | Émettre une facture ou une pièce de facturation | P1 | MVP | S |
| US-14 | Finance | Mettre à jour le statut financier d’une opération | P1 | MVP | S |
| US-15 | Finance | Exporter les données comptables et la piste d’audit | P2 | V1.1 | M |
| US-16 | Pilotage | Consulter les indicateurs d’abonnés et d’occupation | P2 | V1.1 | M |
| US-17 | Pilotage | Exporter des états statistiques | P3 | V1.2 | S |
| US-18 | Exploitation opérationnelle et maintenance | Déclarer un incident sur un équipement de parking | P2 | V1.1 | M |
| US-19 | Exploitation opérationnelle et maintenance | Consulter le statut d’un incident transmis à un prestataire de maintenance | P2 | V1.1 | S |
| US-20 | Interopérabilité | Intégrer un partenaire via SOAP | P1 | MVP | M |
| US-21 | Interopérabilité | Rejouer un flux partenaire en erreur | P2 | V1.1 | S |
| US-22 | API | Exposer une API REST métier sécurisée | P1 | MVP | M |
| US-23 | Administration & Sécurité | Gérer les rôles, habilitations et le journal d’audit | P1 | MVP | M |

## 4. Récits détaillés

### US-01 - Créer un site de parking

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Référentiel | Disposer d’un référentiel exploitable pour un nouveau parking. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’aucun site n’existe encore pour un nouveau parking, quand le gestionnaire enregistre un site avec son identifiant, son libellé et son statut, alors le site est créé dans le référentiel avec ses attributs obligatoires.

**Critères d’acceptation**
- Étant donné qu’un code site existe déjà, quand le gestionnaire tente de créer un nouveau site avec ce même code, alors la création est refusée avec un message explicite.
- Étant donné qu’un site est créé avec tous les champs obligatoires, quand l’enregistrement est validé, alors le site devient consultable dans le référentiel.
- Étant donné qu’un champ obligatoire est absent, quand le gestionnaire valide la création, alors l’enregistrement est rejeté et les anomalies sont signalées.

**Règles de gestion détaillées**
- Le code du site est unique dans tout le référentiel.
- La suppression physique d’un site n’est pas autorisée dès lors qu’il est référencé par des abonnements, réservations ou factures ; seule la désactivation est permise.
- Toute création de site doit être horodatée et associée à l’utilisateur initiateur.

**Élément de priorisation :** Socle indispensable pour rattacher toutes les autres données métier.

### US-02 - Paramétrer les zones et capacités d’un site

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Référentiel | Maîtriser la capacité commerciale réellement vendable. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’un site est actif, quand le gestionnaire définit ses zones et leurs capacités, alors le stock exploitable est enregistré et utilisable par les traitements de réservation et d’abonnement.

**Critères d’acceptation**
- Étant donné qu’une zone est ajoutée avec une capacité positive, quand l’enregistrement est validé, alors la zone est rattachée au site avec sa capacité disponible.
- Étant donné qu’un code de zone existe déjà pour le même site, quand le gestionnaire tente de l’utiliser une seconde fois, alors la création est refusée.
- Étant donné qu’une réduction de capacité ferait passer le stock en dessous des allocations déjà confirmées, quand le gestionnaire valide la modification, alors la modification est bloquée.

**Règles de gestion détaillées**
- Le code d’une zone est unique à l’intérieur d’un site.
- La capacité d’une zone doit être strictement positive ou nulle uniquement dans le cas d’une fermeture volontaire de zone.
- Le calcul de disponibilité ne peut jamais exposer une capacité inférieure aux engagements déjà confirmés.

**Élément de priorisation :** Condition préalable au contrôle fiable des disponibilités.

### US-03 - Configurer les horaires d’ouverture et exceptions

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Référentiel | Fiabiliser les règles temporelles d’exploitation. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’un site actif dispose d’un planning standard, quand le gestionnaire configure ses horaires d’ouverture et ses exceptions, alors les calculs de disponibilité appliquent automatiquement ces règles.

**Critères d’acceptation**
- Étant donné qu’un créneau demandé est hors horaires d’ouverture, quand une vérification de disponibilité est effectuée, alors le créneau est renvoyé comme indisponible.
- Étant donné qu’une fermeture exceptionnelle est enregistrée, quand une recherche est faite sur la période concernée, alors l’exception prime sur l’horaire standard.
- Étant donné que deux règles se chevauchent sur le même périmètre, quand le gestionnaire valide la saisie, alors le système signale le conflit.

**Règles de gestion détaillées**
- Une règle exceptionnelle est prioritaire sur une règle récurrente.
- Pour une même période et un même site, une seule version active d’horaire est autorisée.
- L’ensemble des traitements temporels utilise le fuseau horaire du site.

**Élément de priorisation :** Évite les réservations sur des périodes de fermeture et sécurise les calculs.

### US-04 - Définir les grilles tarifaires et règles d’application

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Référentiel | Appliquer les montants métier de manière uniforme. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un site et ses catégories d’offre sont configurés, quand le gestionnaire publie une règle tarifaire, alors les calculs de réservation et d’abonnement utilisent le tarif applicable selon la date, le profil et le type d’offre.

**Critères d’acceptation**
- Étant donné qu’une règle tarifaire possède une date de début et une date de fin valides, quand elle est publiée, alors elle devient sélectionnable par les moteurs de calcul.
- Étant donné que deux règles applicables se recouvrent sur le même périmètre, quand le gestionnaire tente d’en publier une nouvelle, alors le système refuse le conflit ou impose un arbitrage explicite.
- Étant donné qu’un gestionnaire simule un calcul avant publication, quand il sélectionne un profil, une offre et une date, alors le montant retourné correspond à la règle la plus spécifique.

**Règles de gestion détaillées**
- Une seule règle tarifaire active peut exister pour une même combinaison site/offre/profil/période.
- La règle la plus spécifique prévaut sur une règle générique.
- Une facture émise n’est pas recalculée rétroactivement par une modification tarifaire ultérieure.

**Élément de priorisation :** Noyau de la valeur métier et base des traitements financiers.

### US-05 - Créer ou mettre à jour une fiche abonné

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Abonnés | Constituer une base abonné fiable et réutilisable. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’un agent habilité dispose des informations d’identification d’un client, quand il crée ou met à jour une fiche abonné, alors la fiche est enregistrée, contrôlée et historisée.

**Critères d’acceptation**
- Étant donné qu’une fiche comporte les informations obligatoires, quand l’agent valide l’enregistrement, alors la fiche est créée avec un identifiant unique.
- Étant donné qu’une mise à jour porte sur une fiche existante, quand la validation est confirmée, alors la nouvelle valeur est enregistrée sans perte d’historique.
- Étant donné qu’un doublon probable est détecté sur les données d’identification, quand l’agent tente de créer une nouvelle fiche, alors le système signale le risque de doublon.

**Règles de gestion détaillées**
- Les informations minimales d’identification et de contact sont obligatoires.
- Les mises à jour sont historisées avec l’ancienne et la nouvelle valeur.
- La fusion de fiches abonnés reste une opération distincte et contrôlée.

**Élément de priorisation :** Pré-requis à toute souscription, réservation et traçabilité client.

### US-06 - Souscrire un abonnement

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Abonnements | Permettre la commercialisation de l’offre d’abonnement. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un abonné est éligible, qu’un site est actif et qu’un tarif valide existe, quand l’agent souscrit un abonnement, alors le contrat est créé avec sa période de validité, son statut initial et son montant calculé.

**Critères d’acceptation**
- Étant donné qu’un tarif applicable existe, quand l’agent crée un abonnement avec une date de début valide, alors le contrat est enregistré avec son échéance calculée.
- Étant donné qu’une formule incompatible est choisie pour le site ou le profil d’abonné, quand l’agent valide la souscription, alors la création est refusée.
- Étant donné qu’une souscription démarre en cours de période, quand l’abonnement est confirmé, alors le montant initial respecte la règle de proratisation configurée.

**Règles de gestion détaillées**
- Un abonnement actif de même type sur le même site n’est autorisé qu’en fonction des règles de cumul définies.
- La date de début ne peut être postérieure à la date de fin calculée ou saisie.
- Le numéro de contrat est généré de manière unique et non réutilisable.

**Élément de priorisation :** Cas d’usage central de la régie pour les recettes récurrentes.

### US-07 - Renouveler un abonnement

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Abonnements | Sécuriser la continuité des droits d’accès et des revenus. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’un abonnement arrive à échéance ou vient d’expirer, quand l’agent déclenche son renouvellement, alors une nouvelle période de validité et les éléments financiers associés sont créés sans perte d’historique.

**Critères d’acceptation**
- Étant donné qu’un abonnement actif est renouvelé avant son échéance, quand le renouvellement est confirmé, alors la nouvelle période commence à la fin de la période en cours.
- Étant donné qu’un abonnement expiré est renouvelé après interruption, quand l’agent valide l’opération, alors la nouvelle période commence à la date de reprise définie.
- Étant donné qu’un renouvellement créerait un chevauchement interdit, quand il est validé, alors l’opération est rejetée.

**Règles de gestion détaillées**
- Le renouvellement conserve le rattachement à l’abonné et au site sauf modification explicitement autorisée.
- L’historique du contrat initial et celui du renouvellement doivent rester consultables.
- Le tarif appliqué au renouvellement est celui en vigueur à la date de renouvellement ou à la date d’effet, selon la règle métier paramétrée.

**Élément de priorisation :** Priorité élevée pour limiter les ruptures de service et les pertes de revenus.

### US-08 - Suspendre, résilier ou réactiver un abonnement

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Abonnements | Gérer proprement le cycle de vie contractuel. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un abonnement existe, quand l’agent applique une suspension, une résiliation ou une réactivation autorisée, alors le statut du contrat, ses dates et ses effets métier sont mis à jour et historisés.

**Critères d’acceptation**
- Étant donné qu’un abonnement actif est suspendu, quand l’agent valide l’opération, alors le statut devient suspendu et le droit associé est neutralisé selon la date d’effet.
- Étant donné qu’un abonnement est résilié, quand la résiliation est confirmée, alors le contrat ne peut plus être utilisé pour de nouveaux droits à compter de la date d’effet.
- Étant donné qu’un abonnement suspendu est réactivable, quand l’agent déclenche la réactivation, alors le statut redevient actif selon les règles autorisées.

**Règles de gestion détaillées**
- Un motif est obligatoire pour une suspension ou une résiliation.
- La réactivation n’est autorisée que depuis des statuts explicitement réactivables.
- Toute incidence financière complémentaire fait l’objet d’une trace distincte.

**Élément de priorisation :** Indispensable pour la gestion réelle des contrats et des exceptions métier.

### US-09 - Consulter les disponibilités

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Réservations | Vérifier la capacité avant engagement commercial. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’un site est ouvert sur une période donnée, quand l’agent recherche les disponibilités par site, zone, catégorie et créneau, alors le système retourne le stock restant exploitable.

**Critères d’acceptation**
- Étant donné qu’un site est ouvert et dispose de capacité libre, quand l’agent lance une recherche, alors le nombre de places disponibles est affiché par périmètre demandé.
- Étant donné qu’une période est fermée par horaire standard ou exceptionnel, quand la recherche est exécutée, alors aucune disponibilité n’est retournée.
- Étant donné qu’une période de recherche est invalide, quand l’agent soumet la requête, alors le système rejette la demande avec une explication claire.

**Règles de gestion détaillées**
- La disponibilité correspond à la capacité théorique diminuée des allocations confirmées sur le même périmètre.
- Les réservations annulées ne consomment plus de stock.
- La granularité de calcul suit la configuration métier du site.

**Élément de priorisation :** Précondition à une réservation fiable et démonstration forte pour le métier.

### US-10 - Créer une réservation

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Réservations | Enregistrer un engagement commercial ponctuel. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un créneau est disponible et qu’un client est identifié, quand l’agent confirme une réservation, alors la réservation est créée avec son identifiant, son statut et son montant estimé.

**Critères d’acceptation**
- Étant donné qu’un créneau est libre, quand la réservation est confirmée, alors le stock disponible est décrémenté et la réservation reçoit un identifiant unique.
- Étant donné qu’aucune capacité n’est disponible au moment de la confirmation, quand l’agent tente de créer la réservation, alors l’opération est refusée.
- Étant donné qu’un tarif est applicable au créneau choisi, quand la réservation est créée, alors un montant estimatif est associé à la réservation.

**Règles de gestion détaillées**
- Une réservation doit être rattachée à un site, une période et un demandeur identifiés.
- Le statut initial de la réservation est défini par la règle métier de confirmation en vigueur.
- Le prix estimatif repose sur le tarif applicable au moment de la confirmation, sauf règle contraire documentée.

**Élément de priorisation :** Fonction métier visible immédiatement dans une démonstration.

### US-11 - Modifier ou annuler une réservation

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Réservations | Permettre la gestion des changements sans perte de traçabilité. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’une réservation existe dans un statut modifiable, quand l’agent change son créneau ou l’annule, alors le nouvel état de la réservation, le stock et les impacts financiers sont recalculés et historisés.

**Critères d’acceptation**
- Étant donné qu’une réservation peut encore être modifiée, quand l’agent choisit un nouveau créneau disponible, alors la réservation est mise à jour et le stock est ajusté.
- Étant donné qu’une annulation intervient sur une réservation confirmée, quand l’opération est validée, alors la réservation passe à l’état annulé et la capacité est restituée.
- Étant donné qu’une réservation dépasse le délai limite de modification, quand l’agent tente de la changer, alors l’opération est refusée.

**Règles de gestion détaillées**
- Une réservation annulée n’est jamais supprimée physiquement.
- Les écarts financiers induits par une modification sont conservés en trace métier.
- La politique de modification et d’annulation dépend du délai limite configuré.

**Élément de priorisation :** Complète la boucle de gestion des réservations et couvre les cas réels.

### US-12 - Calculer les montants facturables

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Finance | Fiabiliser le moteur de calcul financier. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un abonnement ou une réservation est éligible à la facturation, quand le moteur de calcul est exécuté, alors le montant, la période de référence et les éléments de calcul sont produits.

**Critères d’acceptation**
- Étant donné qu’un abonnement actif doit être facturé, quand le calcul est lancé, alors le montant calculé correspond au tarif et à la période applicables.
- Étant donné qu’une réservation facturable existe, quand le calcul est lancé, alors le montant est déterminé selon la durée, le créneau ou la règle forfaitaire configurée.
- Étant donné que deux calculs sont relancés avec les mêmes entrées, quand ils sont comparés, alors ils produisent le même résultat.

**Règles de gestion détaillées**
- Le moteur de calcul doit être déterministe à données d’entrée identiques.
- Un calcul validé et déjà facturé ne peut être altéré sans trace métier explicite.
- Les éléments ayant servi au calcul doivent rester auditables.

**Élément de priorisation :** Nécessaire pour sécuriser la démonstration des flux financiers.

### US-13 - Émettre une facture ou une pièce de facturation

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Finance | Transformer les éléments calculés en document financier exploitable. | P1 | MVP | S |

**Récit formulé :** Étant donné que des éléments facturables ont été calculés et validés, quand l’agent lance l’émission, alors une facture ou pièce de facturation est générée avec une référence unique et des lignes détaillées.

**Critères d’acceptation**
- Étant donné qu’au moins un élément facturable validé existe, quand l’émission est lancée, alors une pièce de facturation est créée.
- Étant donné qu’une facture est émise, quand son contenu est consulté, alors le total correspond à la somme de ses lignes.
- Étant donné qu’aucun élément facturable n’est disponible, quand l’agent tente d’émettre une facture, alors l’opération est refusée.

**Règles de gestion détaillées**
- La référence de facture est unique et non réattribuable.
- La facture conserve un instantané des données ayant servi à son émission.
- L’annulation d’une facture suit un processus métier distinct et tracé ; elle ne se fait pas par suppression.

**Élément de priorisation :** Objet métier tangible attendu par les parties prenantes financières.

### US-14 - Mettre à jour le statut financier d’une opération

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Finance | Suivre l’avancement du recouvrement et des anomalies. | P1 | MVP | S |

**Récit formulé :** Étant donné qu’une facture ou une opération financière existe, quand un événement de paiement, de rejet ou d’annulation est enregistré, alors le statut financier est mis à jour et tracé.

**Critères d’acceptation**
- Étant donné qu’un paiement valide est enregistré, quand l’opération est confirmée, alors le statut passe à payé selon le workflow autorisé.
- Étant donné qu’un rejet est reçu, quand il est intégré, alors le statut reflète l’échec et reste visible pour traitement.
- Étant donné qu’une opération est déjà clôturée, quand un second règlement identique est injecté, alors le doublon est rejeté.

**Règles de gestion détaillées**
- Les transitions de statut suivent un workflow contrôlé.
- La date de l’événement financier est obligatoire.
- Une opération soldée ne peut être réglée une seconde fois sans procédure d’exception.

**Élément de priorisation :** Indispensable pour donner une vision fiable des encaissements et anomalies.

### US-15 - Exporter les données comptables et la piste d’audit

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Finance | Faciliter le rapprochement comptable et les contrôles. | P2 | V1.1 | M |

**Récit formulé :** Étant donné que des opérations financières sont stabilisées, quand le gestionnaire financier demande un export ou une traçabilité, alors le système produit un jeu de données exploitable et une piste d’audit associée.

**Critères d’acceptation**
- Étant donné qu’une période et un statut sont sélectionnés, quand l’export est demandé, alors seules les opérations correspondantes sont incluses.
- Étant donné qu’un export a été généré, quand il est rapproché avec les opérations source, alors chaque ligne d’export est traçable.
- Étant donné qu’un utilisateur non habilité tente un export, quand la demande est soumise, alors l’accès est refusé.

**Règles de gestion détaillées**
- Chaque export doit être horodaté et identifié de manière unique.
- Le contenu exporté correspond à un instantané des données au moment de la génération.
- Les droits d’export sont limités aux rôles financiers habilités.

**Élément de priorisation :** Important pour l’exploitation réelle, mais peut suivre le MVP.

### US-16 - Consulter les indicateurs d’abonnés et d’occupation

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Pilotage | Permettre le pilotage opérationnel des sites. | P2 | V1.1 | M |

**Récit formulé :** Étant donné que des données d’abonnement et de réservation existent, quand le responsable d’exploitation demande des indicateurs sur une période, alors le système restitue les volumes, répartitions et taux d’occupation attendus.

**Critères d’acceptation**
- Étant donné qu’une période et un site sont sélectionnés, quand la consultation est lancée, alors les indicateurs sont calculés pour ce périmètre.
- Étant donné que des réservations annulées existent, quand le taux d’occupation est calculé, alors ces réservations ne sont pas prises en compte.
- Étant donné qu’aucune donnée n’existe sur le périmètre demandé, quand la consultation est exécutée, alors un résultat vide explicite est retourné.

**Règles de gestion détaillées**
- Le taux d’occupation est calculé à partir des allocations confirmées rapportées à la capacité exploitable.
- Les indicateurs sont filtrables au minimum par site et période.
- Les définitions de calcul doivent rester stables et documentées pour garantir la comparabilité.

**Élément de priorisation :** Fort intérêt métier pour la démonstration, mais après le socle transactionnel.

### US-17 - Exporter des états statistiques

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Pilotage | Partager les indicateurs avec d’autres acteurs de la régie. | P3 | V1.2 | S |

**Récit formulé :** Étant donné que des indicateurs ont été calculés sur un périmètre donné, quand le responsable d’exploitation demande un export statistique, alors le système produit un état structuré conforme aux filtres sélectionnés.

**Critères d’acceptation**
- Étant donné qu’un filtre site/période est appliqué, quand l’export est lancé, alors le contenu exporté correspond exactement à ce périmètre.
- Étant donné qu’un état statistique est généré, quand il est ouvert, alors il indique la date et l’heure de génération.
- Étant donné qu’un utilisateur non autorisé lance un export, quand la demande est validée, alors l’export est refusé.

**Règles de gestion détaillées**
- Les exports statistiques ne doivent pas exposer de données personnelles non nécessaires.
- Le format d’export retenu doit être exploitable sans transformation manuelle lourde.
- Chaque export conserve la trace des filtres ayant servi à sa production.

**Élément de priorisation :** Valeur utile mais différable pour une première démonstration.

### US-18 - Déclarer un incident sur un équipement de parking

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Exploitation opérationnelle et maintenance | Déclencher rapidement la prise en charge d’un incident d’exploitation sur un équipement de parking. | P2 | V1.1 | M |

**Récit formulé :** Étant donné qu’un agent d’exploitation constate une panne ou une anomalie sur un équipement de parking, quand il déclare l’incident avec les informations utiles, alors le système enregistre la déclaration, lui attribue un identifiant et la transmet au prestataire de maintenance concerné.

**Critères d’acceptation**
- Étant donné qu’un équipement identifié et un site valide sont renseignés, quand l’agent valide la déclaration, alors l’incident est créé avec un identifiant unique et un statut initial.
- Étant donné qu’un champ obligatoire est absent ou incohérent, quand l’agent soumet la déclaration, alors l’enregistrement est refusé avec un message explicite.
- Étant donné qu’un incident similaire est déjà ouvert sur le même équipement, quand une nouvelle déclaration est tentée, alors le système signale le doublon ou demande une confirmation explicite selon la règle métier retenue.

**Règles de gestion détaillées**
- Une déclaration d’incident doit être rattachée au minimum à un site, un équipement, un type d’incident, un niveau de criticité et un déclarant.
- Le système ne doit pas être limité à un seul prestataire de maintenance ; le prestataire cible peut dépendre du site, du type d’équipement ou d’une règle d’affectation.
- Toute déclaration doit être horodatée et rester traçable, même en cas d’échec de transmission initiale vers le prestataire.

**Élément de priorisation :** Forte valeur d’exploitation pour relier les besoins métier de terrain aux futures intégrations partenaires de maintenance.

### US-19 - Consulter le statut d’un incident transmis à un prestataire de maintenance

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Exploitation opérationnelle et maintenance | Suivre l’avancement d’une prise en charge de maintenance sans perdre la visibilité opérationnelle côté régie. | P2 | V1.1 | S |

**Récit formulé :** Étant donné qu’un incident a été transmis à un prestataire de maintenance, quand un agent d’exploitation consulte son suivi, alors le système restitue le statut courant, les informations utiles de traitement et l’historique minimal des mises à jour reçues.

**Critères d’acceptation**
- Étant donné qu’un incident dispose d’un identifiant de suivi partenaire, quand l’agent consulte son dossier, alors le statut courant du traitement est affiché.
- Étant donné qu’un prestataire renvoie une évolution d’état ou une information de résolution, quand cette information est intégrée, alors elle devient visible pour l’agent avec son horodatage.
- Étant donné qu’aucune information de suivi n’est encore disponible, quand l’agent consulte l’incident, alors le système renvoie un état explicite sans erreur trompeuse.

**Règles de gestion détaillées**
- Le suivi doit distinguer au minimum les statuts de déclaration, prise en compte, intervention en cours, résolu et rejeté ou impossible.
- Le système doit conserver le lien entre l’identifiant interne d’incident et l’identifiant éventuel du prestataire.
- La consultation du suivi reste indépendante du prestataire effectivement sélectionné pour ne pas enfermer le modèle sur un acteur unique.

**Élément de priorisation :** Complète la boucle de gestion des incidents d’exploitation et prépare une intégration SOAP utile métierement.

### US-20 - Intégrer un partenaire via SOAP

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Interopérabilité | Assurer l’échange de données avec l’écosystème externe de la régie. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un contrat d’échange partenaire est configuré, quand un message SOAP doit être envoyé ou reçu, alors le système traite l’échange, applique les contrôles nécessaires et enregistre le résultat métier et technique.

**Critères d’acceptation**
- Étant donné qu’un message conforme au contrat partenaire est transmis, quand il est traité, alors il est accepté et son résultat est tracé.
- Étant donné qu’un message ne respecte pas le contrat attendu, quand il est reçu, alors il est rejeté avec une erreur exploitable.
- Étant donné qu’un même message est reçu deux fois avec le même identifiant fonctionnel, quand il est traité, alors il ne produit pas deux effets métier.

**Règles de gestion détaillées**
- Tout échange partenaire doit porter un identifiant de corrélation.
- Le mapping entre contrat SOAP et modèle métier est isolé dans la couche d’intégration.
- La gestion d’idempotence est obligatoire pour les flux sensibles.

**Élément de priorisation :** Exigence structurante du projet et élément différenciant de la démonstration.

### US-21 - Rejouer un flux partenaire en erreur

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Interopérabilité | Réduire les incidents d’intégration et sécuriser l’exploitation. | P2 | V1.1 | S |

**Récit formulé :** Étant donné qu’un flux partenaire a échoué de manière rejouable, quand un opérateur habilité déclenche le rejeu, alors le système reprocessus le flux sans dupliquer ses effets métier.

**Critères d’acceptation**
- Étant donné qu’un flux est dans un statut rejouable, quand l’opérateur lance le rejeu, alors une nouvelle tentative est exécutée et horodatée.
- Étant donné qu’un flux a déjà produit un effet métier, quand le rejeu est tenté avec le même identifiant d’idempotence, alors aucun doublon n’est créé.
- Étant donné qu’un utilisateur non habilité tente un rejeu, quand l’action est soumise, alors elle est refusée.

**Règles de gestion détaillées**
- Le payload d’origine doit rester conservé et non modifiable.
- Le rejeu n’est autorisé que pour les flux techniquement ou fonctionnellement éligibles.
- Chaque tentative de rejeu doit être journalisée avec son résultat.

**Élément de priorisation :** Très utile à l’exploitation, mais second après l’échange nominal.

### US-22 - Exposer une API REST métier sécurisée

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| API | Permettre la consommation du socle métier par des systèmes tiers. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un système consommateur est authentifié et autorisé, quand il appelle un service REST publié, alors le système retourne ou enregistre les données métier conformément au contrat d’API et journalise l’appel.

**Critères d’acceptation**
- Étant donné qu’un appel respecte le contrat et les droits d’accès, quand il est exécuté, alors la réponse renvoie le résultat attendu avec le code de retour approprié.
- Étant donné qu’une requête comporte des données invalides, quand l’API est appelée, alors la réponse expose une erreur de validation exploitable.
- Étant donné qu’un consommateur n’est pas autorisé, quand il appelle un endpoint protégé, alors l’accès est refusé et tracé.

**Règles de gestion détaillées**
- Les endpoints sont versionnés et documentés.
- Une version d’API ne doit pas introduire de rupture de contrat non maîtrisée.
- Les champs sensibles exposés varient selon les droits du consommateur.

**Élément de priorisation :** Nécessaire au découplage futur des interfaces et intégrations.

### US-23 - Gérer les rôles, habilitations et le journal d’audit

| Épic | Valeur métier | Priorité | Lot | Taille |
|---|---|---|---|---|
| Administration & Sécurité | Maîtriser la sécurité fonctionnelle et la traçabilité. | P1 | MVP | M |

**Récit formulé :** Étant donné qu’un administrateur de sécurité est habilité, quand il attribue un rôle ou consulte le journal d’audit, alors les permissions sont appliquées et les actions sensibles restent traçables.

**Critères d’acceptation**
- Étant donné qu’un rôle est attribué à un utilisateur, quand l’affectation est validée, alors les droits correspondants deviennent effectifs.
- Étant donné qu’une action sensible est exécutée, quand l’opération est terminée, alors une trace d’audit consultable est enregistrée.
- Étant donné qu’un utilisateur sans droit suffisant tente d’accéder à une fonction sensible, quand l’action est soumise, alors l’accès est refusé.

**Règles de gestion détaillées**
- Les habilitations suivent le principe du moindre privilège.
- Le journal d’audit est immuable sur le plan fonctionnel.
- Les événements sensibles doivent au minimum conserver la date, l’utilisateur, l’action et le résultat.

**Élément de priorisation :** Exigence transverse essentielle pour une démonstration crédible.

## 5. Contraintes transverses à conserver hors user stories

- Le socle technique cible reste Java, Spring et MySQL.
- Le déploiement doit viser AWS avec haute disponibilité et mise à l’échelle.
- Les échanges partenaires SOAP, l’exposition REST, la sécurité, la journalisation, la supervision et la sauvegarde demeurent des exigences transverses à piloter dans le backlog comme contraintes et enablers.
- Les critères de sécurité, d’observabilité et de performance doivent compléter chaque récit au moment du raffinement d’itération.
