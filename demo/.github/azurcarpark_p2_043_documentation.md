# Roadmap P2.043 — Implémenter le client SOAP sécurisé avec gestion des erreurs

## Référence backlog

- **Tâche** : P2.043
- **User story associée** : US-18
- **Domaine** : Intégration partenaires
- **Libellé** : Implémenter le client SOAP sécurisé avec gestion des erreurs

---

## Travail attendu

Le backlog prévoit explicitement :

- configurer le client SOAP avec timeouts, authentification et journalisation ;
- gérer les erreurs techniques, rejets fonctionnels et indisponibilités partenaire ;
- normaliser le résultat du flux pour le domaine métier.

---

## Critères de terminé du backlog

La tâche est terminée si :

- un appel SOAP nominal fonctionne sur un stub ou mock ;
- les timeouts et fautes SOAP sont transformés en erreurs gérées ;
- les logs permettent de tracer la requête et la réponse sans exposer de secret.

---

## Objectif

Mettre en place le **client SOAP runtime** permettant à **azurcarpark** de dialoguer de manière fiable et sécurisée avec un partenaire de maintenance de barrières, en s’appuyant sur le contrat et les mappings déjà définis en **P2.042**.

Pour cette première itération, le partenaire de référence reste **AAM — Azur Access Maintenance**. Toutefois, l’implémentation ne doit pas enfermer le projet dans un seul prestataire : le socle doit rester réutilisable pour d’autres partenaires de maintenance à venir.

Cette tâche doit permettre :

- d’exécuter un appel SOAP réel ou simulé à partir des artefacts générés ;
- de sécuriser la communication sortante ;
- de maîtriser les erreurs techniques et fonctionnelles ;
- d’exposer au domaine métier un résultat ou une erreur normalisés ;
- de préparer l’orchestration métier et la journalisation d’échange de **P2.044** sans les implémenter ici.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- module `azurcarpark-integration` dédié aux intégrations externes SOAP ;
- un contrat SOAP partenaire et des mappings déjà posés en **P2.042** ;
- un socle de gestion d’erreurs standardisé en **P1.003** ;
- un socle sécurité en **P1.004** ;
- un socle d’audit et de corrélation en **P1.005** ;
- des logs SOAP structurés définis dans le socle d’observabilité.

Dans l’état actuel du projet, **P2.042** a déjà produit les éléments suivants :

- un WSDL versionné pour **AAM** ;
- des artefacts CXF générés ;
- le contrat interne `PartnerMaintenancePort` ;
- les commandes, résultats et enums métier internes ;
- les mappers SOAP requête / réponse ;
- la conversion structurée des faults SOAP en `PartnerMaintenanceFault` et `PartnerMaintenanceError`.

**P2.043** vient donc au-dessus de ce socle pour rendre l’intégration **exécutable**, **résiliente** et **traçable**.

---

## Décision d’architecture recommandée

Le client SOAP doit être implémenté selon les principes suivants :

### 1. Un adaptateur AAM dédié dans `azurcarpark-integration`

Le client runtime doit être porté par un adaptateur technique dédié au partenaire de référence, par exemple :

- `AamMaintenanceAdapter`

Cet adaptateur implémente le contrat interne :

- `PartnerMaintenancePort`

Ainsi, le domaine métier continue de dépendre d’un **port interne stable**, et non des classes générées par CXF.

### 2. Le contrat interne reste générique

Même si le premier partenaire est **AAM**, l’API interne ne doit pas être renommée ni spécialisée à l’excès.

Les types tels que :

- `PartnerMaintenancePort`
- `MaintenanceRequestCommand`
- `MaintenanceRequestResult`
- `MaintenanceRequestStatusResult`

restent le **contrat stable** côté application. Chaque futur prestataire ajoute ensuite sa propre implémentation technique.

### 3. Le client SOAP est configuré par propriétés

Les paramètres techniques du client doivent être externalisés :

- endpoint partenaire ;
- login / mot de passe ou autre mécanisme d’authentification ;
- timeouts de connexion et de réponse ;
- options de retry ;
- activation éventuelle d’un mode stub ou mock.

Aucun secret ne doit être codé en dur dans le code Java.

### 4. La gestion des erreurs distingue trois niveaux

Le client doit distinguer clairement :

- les **rejets fonctionnels SOAP** du partenaire ;
- les **indisponibilités techniques transitoires** ;
- les **erreurs techniques non prévues**.

Cette séparation est indispensable pour permettre ensuite à **P2.044** de prendre des décisions métier cohérentes.

### 5. La journalisation reste technique dans P2.043

P2.043 doit produire des logs SOAP exploitables et corrélés, mais ne doit pas encore implémenter la **journalisation métier persistée des échanges** prévue en **P2.044**.

---

## Roadmap détaillée

### 1. Stabiliser le point d’entrée du client SOAP

Vérifier que le contrat interne défini en **P2.042** est suffisant pour porter l’appel runtime.

À confirmer :

- opérations exposées par `PartnerMaintenancePort` ;
- types d’entrée / sortie ;
- mode de propagation des erreurs ;
- conventions pour le partenaire AAM.

L’objectif est d’éviter d’introduire dans le domaine métier une dépendance directe au client CXF.

**Livrable** : contrat interne validé pour l’exécution runtime.

---

### 2. Créer la configuration technique du client AAM

Mettre en place une configuration dédiée au partenaire AAM, par exemple via :

- `AamSoapProperties`
- `AamSoapClientConfig`

Paramètres minimaux recommandés :

- `endpoint`
- `username`
- `password`
- `connectionTimeoutMs`
- `receiveTimeoutMs`
- `retryEnabled`
- `maxAttempts`
- `backoffMs`

Cette configuration doit être portée par Spring et externalisée dans les fichiers de propriétés appropriés.

**Livrable** : configuration externalisée et injectable du client SOAP.

---

### 3. Instancier le client CXF à partir des artefacts générés

Créer le point d’instanciation du client à partir des classes générées depuis le WSDL AAM.

L’implémentation doit :

- créer le port SOAP ;
- appliquer l’URL réelle ou simulée du partenaire ;
- préparer l’injection des timeouts et de l’authentification ;
- rester confinée au module `azurcarpark-integration`.

Il est recommandé de centraliser cette logique dans la configuration plutôt que de l’éparpiller dans le service métier.

**Livrable** : port SOAP AAM instanciable en contexte Spring.

---

### 4. Mettre en place l’authentification sortante

Configurer l’authentification nécessaire à l’appel du partenaire.

Pour la première itération démonstrative, une authentification simple de type :

- Basic auth HTTP ;
- ou credentials SOAP via le client CXF ;

est acceptable, à condition qu’elle soit :

- externalisée ;
- documentée ;
- non loggée ;
- facilement remplaçable plus tard.

Le choix exact dépend du contrat technique du stub AAM retenu pour la démo.

**Livrable** : authentification sortante fonctionnelle et non sensible.

---

### 5. Configurer les timeouts de connexion et de réponse

Le client doit protéger l’application contre les blocages réseau ou partenaire.

Configurer explicitement :

- timeout de connexion ;
- timeout d’attente de réponse.

Ces timeouts doivent être pilotés par configuration, avec des valeurs adaptées à une démonstration mais cohérentes avec un usage réel.

**Livrable** : timeouts configurés et testables.

---

### 6. Implémenter l’adaptateur runtime AAM

Créer l’implémentation principale du port interne, par exemple :

- `AamMaintenanceAdapter`

Cette classe doit :

1. recevoir une commande métier ;
2. utiliser `AamMaintenanceSoapRequestMapper` ;
3. appeler le port SOAP généré ;
4. convertir la réponse avec `AamMaintenanceSoapResponseMapper` ;
5. retourner un résultat interne normalisé ;
6. intercepter et convertir les faults et erreurs techniques.

**Livrable** : adaptateur AAM implémentant `PartnerMaintenancePort`.

---

### 7. Définir la stratégie de traitement des faults SOAP

À partir des règles déjà documentées en **P2.042**, implémenter la transformation des faults SOAP en erreurs gérées.

Cas à couvrir au minimum :

- `INVALID_REQUEST`
- `UNKNOWN_EQUIPMENT`
- `DUPLICATE_REQUEST`
- `SERVICE_UNAVAILABLE`
- `TECHNICAL_ERROR`

Recommandation :

- les rejets fonctionnels ne doivent pas être rejoués automatiquement ;
- les indisponibilités transitoires peuvent être rejouées de manière limitée ;
- les erreurs techniques non prévues doivent être encapsulées proprement.

**Livrable** : faults SOAP transformés en erreurs internes cohérentes.

---

### 8. Gérer les erreurs réseau et indisponibilités partenaire

Au-delà des faults SOAP métier, le client doit gérer :

- échec de connexion ;
- timeout ;
- indisponibilité réseau ;
- réponse invalide ou non conforme ;
- exception technique CXF / JAXB / transport.

Ces erreurs doivent être converties en erreurs applicatives ou techniques maîtrisées, exploitables par la couche supérieure.

**Livrable** : stratégie homogène de gestion des erreurs techniques sortantes.

---

### 9. Introduire une politique de retry limitée

Une stratégie de retry simple et explicite peut être ajoutée pour les indisponibilités temporaires.

Recommandation pour cette phase :

- retry uniquement sur erreurs transitoires ;
- nombre d’essais limité ;
- backoff simple ;
- aucun retry sur rejet fonctionnel partenaire.

Cette politique doit rester modérée pour ne pas compliquer excessivement la démonstration.

**Livrable** : retry borné et documenté.

---

### 10. Préparer un garde-fou de résilience simple

Sans surindustrialiser, prévoir un point d’extension pour éviter que des appels répétés à un partenaire indisponible ne dégradent trop le système.

Selon le niveau de simplicité visé, cela peut être :

- un simple wrapper de résilience ;
- ou une préparation propre à un futur circuit-breaker.

Pour cette tâche, l’important est surtout d’éviter une implémentation figée rendant la résilience future difficile.

**Livrable** : point d’extension de résilience identifié.

---

### 11. Journaliser les échanges SOAP sans exposer de secret

Brancher le client sur le socle de logs SOAP existant.

À journaliser :

- partenaire ;
- opération ;
- direction ;
- statut ;
- durée ;
- `correlationId` ;
- résultat succès / échec ;
- message d’erreur synthétique si nécessaire.

À ne jamais journaliser :

- mot de passe ;
- credentials ;
- header d’authentification brut ;
- payload sensible intégral si non nécessaire.

Le format doit rester cohérent avec le `SoapExchangeLogger` déjà prévu dans le projet.

**Livrable** : logs SOAP structurés, corrélés et non sensibles.

---

### 12. Normaliser le résultat pour la couche métier

Le backlog demande de **normaliser le résultat du flux pour le domaine métier**.

Cela implique de garantir qu’après appel du client SOAP, la couche supérieure reçoit :

- soit un résultat interne clair ;
- soit une erreur interne claire ;
- sans dépendre des classes CXF ni des détails du protocole SOAP.

Cette normalisation est essentielle pour préparer **P2.044**.

**Livrable** : sortie interne stable du client SOAP.

---

### 13. Mettre en place un stub ou mock AAM pour les tests

Créer un environnement de validation permettant de tester le flux nominal et les cas d’erreur sans dépendre d’un partenaire réel.

Le stub ou mock doit au minimum permettre de simuler :

- un appel nominal `createMaintenanceRequest` ;
- un appel nominal `getMaintenanceRequestStatus` ;
- une `MaintenanceFault` ;
- un timeout ou une indisponibilité.

**Livrable** : stub ou mock partenaire exploitable pour les tests automatiques.

---

### 14. Écrire les tests automatiques du client SOAP

Tests minimum recommandés :

#### Tests de configuration
- le client est instancié avec le bon endpoint ;
- les timeouts sont appliqués ;
- l’authentification est injectée sans fuite dans les logs.

#### Tests de flux nominaux
- création d’une demande de maintenance ;
- consultation du statut d’une demande.

#### Tests d’erreur
- rejet fonctionnel SOAP ;
- timeout ;
- indisponibilité partenaire ;
- erreur technique non prévue.

#### Tests de journalisation
- un appel réussi produit un log SOAP exploitable ;
- un appel échoué produit un log SOAP corrélé et non sensible.

**Livrable** : couverture automatique des scénarios principaux.

---

### 15. Documenter le client runtime

Compléter la documentation projet avec une note dédiée au runtime SOAP, par exemple :

- `docs/partner-soap-client.md`

Contenu recommandé :

- propriétés de configuration ;
- stratégie d’authentification ;
- stratégie de timeout ;
- politique de retry ;
- gestion des faults ;
- usage du stub de test ;
- limites de la V1.

**Livrable** : documentation technique du client SOAP.

---

## Ordre conseillé de réalisation

1. Valider le port interne issu de P2.042
2. Créer les propriétés AAM
3. Instancier le client CXF
4. Configurer l’authentification sortante
5. Configurer les timeouts
6. Implémenter `AamMaintenanceAdapter`
7. Gérer les faults SOAP
8. Gérer les erreurs réseau et techniques
9. Ajouter une politique de retry limitée
10. Brancher les logs SOAP
11. Préparer le stub ou mock partenaire
12. Écrire les tests automatiques
13. Documenter le fonctionnement

---

## Structure Java suggérée

```text
azurcarpark-integration
└── src/main/java/com/azurcarpark/demo/integration/
    ├── api/
    │   └── PartnerMaintenancePort.java
    ├── application/
    │   ├── command/
    │   │   └── MaintenanceRequestCommand.java
    │   ├── model/
    │   │   └── PartnerMaintenanceError.java
    │   └── result/
    │       ├── MaintenanceRequestResult.java
    │       └── MaintenanceRequestStatusResult.java
    ├── infrastructure/
    │   └── soap/
    │       ├── aam/
    │       │   ├── config/
    │       │   │   ├── AamSoapProperties.java
    │       │   │   └── AamSoapClientConfig.java
    │       │   ├── client/
    │       │   │   └── AamMaintenanceAdapter.java
    │       │   ├── generated/
    │       │   └── mapper/
    │       │       ├── AamMaintenanceSoapRequestMapper.java
    │       │       └── AamMaintenanceSoapResponseMapper.java
    │       └── model/
    │           └── PartnerMaintenanceFault.java
    └── log/
        ├── SoapExchange.java
        └── SoapExchangeLogger.java
```

Et côté documentation :

```text
docs/
├── partner-soap-contract.md
├── partner-soap-mapping.md
└── partner-soap-client.md
```

---

## Définition de terminé

La tâche P2.043 est terminée si :

- le client SOAP AAM est instancié et appelé depuis `azurcarpark-integration` ;
- un appel nominal fonctionne sur stub ou mock ;
- l’authentification sortante est en place ;
- les timeouts sont configurés ;
- les faults SOAP sont transformés en erreurs gérées ;
- les erreurs réseau et techniques sont gérées proprement ;
- les logs SOAP sont corrélés, exploitables et non sensibles ;
- la couche métier reçoit uniquement des résultats ou erreurs internes normalisés ;
- les tests principaux passent ;
- la documentation runtime est présente dans le projet.

---

## Recommandations de mise en œuvre

- rester simple et démonstratif ;
- ne pas exposer les classes générées CXF hors du module ;
- ne pas coder les secrets en dur ;
- ne pas logguer les informations d’authentification ;
- ne pas introduire ici la persistance du journal d’échange ;
- limiter le retry aux cas transitoires ;
- garder l’implémentation ouverte à d’autres prestataires que **AAM**.

---

## Prochaine étape logique après P2.043

Une fois P2.043 terminé, la suite naturelle sera **P2.044**, qui pourra :

- déclencher l’appel partenaire au bon moment métier ;
- journaliser l’échange au niveau applicatif ;
- distinguer clairement les flux réussis, rejetés ou échoués ;
- rendre ce statut exploitable par les autres modules d’**azurcarpark**.
