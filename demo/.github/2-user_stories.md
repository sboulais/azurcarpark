# Récits utilisateurs de haut niveau - Régie Parcs d’Azur

## Solution de gestion des réservations et abonnements des parkings

**Régie Parcs d’Azur - Ville de Nice**

**Objet**  
Formalisation d’un backlog initial de récits utilisateurs destinés aux développeurs.

**Source d’analyse**  
Document d’analyse des exigences techniques et formelles transmis pour la solution Parcs d’Azur.

**Méthode**  
Rédaction alignée sur les principes de Mike Cohn : orientation valeur, récits de haut niveau, découpage vertical, raffinement ultérieur.

**Date**  
25 mars 2026

Ce document présente les fonctionnalités clés et les besoins utilisateurs identifiés à partir du dossier d’exigences, puis propose un ensemble structuré de récits utilisateurs de haut niveau utilisables comme base de backlog produit.

## 1. Synthèse des fonctionnalités clés et des besoins utilisateurs

- Administration du référentiel des parkings : sites, zones, capacités, horaires, calendriers et règles tarifaires.
- Gestion du cycle de vie des abonnés et des abonnements, avec historisation des opérations contractuelles.
- Gestion des réservations et contrôle de la disponibilité afin de prévenir le surbooking.
- Gestion financière des abonnements et réservations, production de la facturation et suivi des statuts financiers.
- Production d’indicateurs statistiques et d’états de pilotage sur les abonnés, les usages horaires et l’occupation des sites.
- Interopérabilité avec les partenaires via SOAP et exposition d’une API REST pour les systèmes consommateurs.
- Traçabilité, journalisation, habilitations, supervision et exploitabilité de la solution.

## 2. Principes de formulation retenus

- Les récits sont formulés au niveau objectif métier, conformément à l’approche des goal stories, afin de conserver une vision produit compréhensible par la maîtrise d’ouvrage et exploitable par l’équipe Scrum.
- Chaque récit exprime une valeur explicite pour un acteur métier ou un système consommateur.
- Les récits sont rédigés en langage fonctionnel et évitent les découpages purement techniques ; les aspects d’architecture, de sécurité et d’infrastructure sont traités comme contraintes transverses ou enablers techniques.
- Les récits ci-dessous constituent un backlog de haut niveau ; ils devront être raffinés en stories plus petites, testables et planifiables avant leur engagement en sprint.

## 3. Récits utilisateurs de haut niveau

Les récits ci-dessous sont regroupés par domaines fonctionnels. Ils sont formulés selon le modèle « En tant que ..., je souhaite ..., afin de ... » et visent un niveau de granularité compatible avec un backlog de cadrage.

### Référentiel et paramétrage métier

1. En tant que gestionnaire de la régie, je souhaite administrer les parkings, zones, capacités et horaires afin de paramétrer correctement l’offre de stationnement.
2. En tant que gestionnaire de la régie, je souhaite définir les règles tarifaires, calendriers spécifiques et règles de réservation afin de faire appliquer automatiquement les règles métier propres à chaque site.
3. En tant que gestionnaire de la régie, je souhaite activer, désactiver et historiser les éléments du référentiel afin de garantir la traçabilité des évolutions d’exploitation.

### Abonnés et abonnements

4. En tant que gestionnaire des abonnements, je souhaite créer et mettre à jour les fiches abonnés afin de disposer d’un référentiel client fiable et exploitable.
5. En tant que gestionnaire des abonnements, je souhaite gérer différents types d’abonnés et de contrats afin de adapter l’offre aux particuliers, professionnels et institutionnels.
6. En tant que gestionnaire des abonnements, je souhaite souscrire, renouveler, suspendre, résilier et réactiver un abonnement afin de piloter l’intégralité du cycle de vie contractuel.
7. En tant que gestionnaire des abonnements, je souhaite calculer les échéances, proratisations et montants associés aux abonnements afin de fiabiliser la gestion contractuelle et financière.
8. En tant que gestionnaire des abonnements, je souhaite consulter l’historique des opérations sur un abonné et sur son contrat afin de justifier les décisions de gestion et traiter les litiges.

### Réservations et occupation

9. En tant que gestionnaire des réservations, je souhaite enregistrer une réservation sur un site et un créneau donnés afin de allouer la capacité de stationnement de manière maîtrisée.
10. En tant que gestionnaire des réservations, je souhaite modifier ou annuler une réservation selon des règles paramétrables afin de gérer les changements tout en respectant la politique de la Régie.
11. En tant que gestionnaire des réservations, je souhaite contrôler les disponibilités et prévenir le surbooking afin de garantir la cohérence opérationnelle des réservations.
12. En tant que gestionnaire d’exploitation, je souhaite consulter l’historique et le statut des réservations afin de suivre l’usage des parkings et traiter les incidents opérationnels.

### Finance et facturation

13. En tant que gestionnaire financier, je souhaite calculer les montants dus au titre des abonnements et des réservations afin de disposer d’une base de facturation exacte.
14. En tant que gestionnaire financier, je souhaite émettre et suivre les factures ou pièces de facturation afin de sécuriser le recouvrement et le suivi comptable.
15. En tant que gestionnaire financier, je souhaite gérer les statuts financiers des opérations afin de suivre précisément les paiements, rejets, annulations et anomalies.
16. En tant que gestionnaire financier, je souhaite exporter les données financières vers les systèmes comptables tiers afin de faciliter les traitements de rapprochement et de comptabilisation.
17. En tant que responsable de conformité ou d’audit, je souhaite retracer toute opération ayant un impact financier afin de disposer d’une piste d’audit complète.

### Reporting et pilotage

18. En tant que responsable d’exploitation, je souhaite consulter des indicateurs sur les abonnés, les réservations et les taux d’occupation afin de piloter l’activité des parkings.
19. En tant que responsable d’exploitation, je souhaite analyser l’activité par site, période, type d’abonné et plage horaire afin de identifier les tendances d’usage et ajuster l’offre.
20. En tant que direction de la régie, je souhaite disposer d’états statistiques exportables et consolidés afin de faciliter le suivi de performance et la prise de décision.

### Interopérabilité et échanges

21. En tant que système partenaire, je souhaite échanger des données métier avec la solution via des services SOAP afin de synchroniser les informations nécessaires à l’activité de la Régie.
22. En tant que gestionnaire des échanges, je souhaite contrôler, tracer et rejouer les flux en erreur afin de garantir la fiabilité des intégrations partenaires.
23. En tant que système tiers consommateur, je souhaite consommer une API REST versionnée et documentée afin de intégrer de manière stable les services métier de la Régie.

### Exploitation opérationnelle et maintenance

24. En tant qu’agent d’exploitation de la régie, je souhaite déclarer un incident sur un équipement de parking, par exemple une barrière en panne, afin de déclencher sa prise en charge par le prestataire de maintenance approprié.
25. En tant qu’agent d’exploitation de la régie, je souhaite consulter le statut d’un incident déclaré auprès d’un prestataire de maintenance afin de suivre l’avancement de l’intervention et informer les parties prenantes.

### Administration, sécurité et exploitation

26. En tant que administrateur fonctionnel, je souhaite gérer les rôles et habilitations afin de maîtriser les droits d’accès aux fonctions sensibles.
27. En tant que administrateur technique, je souhaite consulter les événements techniques et fonctionnels ainsi que les journaux applicatifs afin de diagnostiquer les incidents et assurer l’exploitation.
28. En tant que responsable sécurité, je souhaite disposer d’une traçabilité des actions sensibles afin de répondre aux exigences de sécurité, d’audit et de conformité.

## 4. Recommandations pour le raffinement Scrum

Avant l’engagement des récits dans des sprints, il est recommandé de :

- compléter chaque récit par des critères d’acceptation métier rédigés avec la maîtrise d’ouvrage ;
- prioriser les récits selon la valeur métier, le risque et les dépendances externes ;
- découper les récits trop larges en tranches verticales de bout en bout ;
- traiter séparément les exigences non fonctionnelles sous forme d’enablers, de définitions of done ou de critères transverses ;
- préparer une version ultérieure du backlog détaillant les scénarios d’erreur, les règles de gestion et les jeux de données de test.

## 5. Conclusion

Le présent ensemble constitue un backlog initial orienté valeur métier. Il permet d’outiller les échanges entre la maîtrise d’ouvrage, les parties prenantes et l’équipe de développement. La prochaine étape consiste à transformer ces récits de haut niveau en stories plus petites, assorties de critères d’acceptation, de règles de gestion détaillées et d’éléments de priorisation.
