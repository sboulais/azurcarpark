# Roadmap P1.007 — Endpoints de santé, logs structurés et métriques

## Référence backlog

- **Tâche** : P1.007
- **User story associée** : US-20
- **Libellé** : Mettre en place les endpoints de santé, logs structurés et métriques

---

## Objectif

Mettre en place le socle minimal d’exploitabilité de l’application **azurcarpark** afin de :

- exposer des endpoints de santé utiles ;
- distinguer l’état applicatif et l’état de la base ;
- standardiser les logs techniques ;
- propager un identifiant de corrélation ;
- exposer des métriques techniques de base visibles en local.

---

## Travail attendu du backlog

Le backlog prévoit explicitement :

- activer les endpoints Actuator utiles à l’exploitation ;
- standardiser les logs structurés pour les appels REST et SOAP ;
- exposer des métriques techniques minimales pour le suivi de l’application.

Le backlog précise aussi que la tâche est terminée si :

- les endpoints de santé distinguent l’état applicatif et l’état de la base ;
- les logs portent un identifiant de corrélation ;
- les métriques applicatives de base sont visibles en local.

---

## Contexte projet

Le projet **azurcarpark** repose actuellement sur :

- Java / Spring Boot ;
- Maven multi-modules ;
- package racine `com.azurcarpark.demo` ;
- MySQL ;
- Flyway via Maven ;
- gestion d’erreurs standardisée en P1.003 ;
- socle sécurité en P1.004 ;
- conventions REST en P1.006.

P1.007 vient compléter ce socle par les éléments d’observabilité de base.

---

## Périmètre fonctionnel

### Inclus
- endpoints Actuator essentiels ;
- health applicatif ;
- health base de données ;
- logs structurés ;
- propagation du `correlationId` ;
- métriques techniques minimales ;
- vérification locale du bon fonctionnement.

### Exclu à ce stade
- supervision centralisée ;
- dashboards Grafana ;
- alerting ;
- tracing distribué ;
- export Prometheus en environnement cible industrialisé si non nécessaire immédiatement.

---

## Décision d’architecture recommandée

Le socle recommandé pour P1.007 est :

- **Spring Boot Actuator** pour la santé et les métriques ;
- **health indicators** standard Spring Boot ;
- logs applicatifs structurés avec champs communs ;
- `correlationId` injecté dans le MDC ;
- exposition locale des métriques via endpoint Actuator.

---

## Roadmap détaillée

### 1. Ajouter les dépendances nécessaires

Vérifier que le module `azurcarpark-boot` contient au minimum :

- `spring-boot-starter-actuator`

Si les logs JSON ne sont pas déjà standardisés autrement, garder pour l’instant un format texte structuré lisible.

**Livrable** : dépendances d’exploitabilité présentes.

---

### 2. Activer les endpoints Actuator utiles

Configurer les endpoints minimaux à exposer.

Recommandation pour la V1 :

- `health`
- `info`
- `metrics`

Éventuellement plus tard :
- `prometheus`

**Livrable** : configuration Actuator dans `application.yml` ou profil adapté.

---

### 3. Distinguer santé applicative et santé base de données

L’objectif est d’obtenir une vision claire :

- état général de l’application ;
- état de la connexion base de données.

À vérifier :
- endpoint `health` actif ;
- contribution `db` visible ;
- état global cohérent.

Si nécessaire, configurer les détails de health visibles en local uniquement.

**Livrable** : endpoint de santé montrant au minimum l’état global et celui de la base.

---

### 4. Définir la politique d’exposition locale

Décider explicitement ce qui est visible en local pour la démonstration.

Recommandation :

- détails health visibles en local ;
- exposition limitée aux endpoints utiles ;
- pas d’ouverture inutile d’endpoints sensibles.

**Livrable** : configuration locale maîtrisée.

---

### 5. Standardiser les logs des appels REST

Définir une structure commune pour les logs REST.

Champs recommandés :

- `correlationId`
- méthode HTTP
- path
- status HTTP
- durée
- utilisateur si disponible
- type d’événement

À minima, il faut pouvoir retrouver :
- la requête ;
- son résultat ;
- le lien avec les autres logs de la même requête.

**Livrable** : convention de log REST appliquée.

---

### 6. Standardiser les logs des appels SOAP

Définir une convention analogue pour les échanges SOAP.

Champs recommandés :

- `correlationId`
- partenaire
- type de flux
- direction
- statut
- durée
- résultat technique

Le but n’est pas encore de logguer tout le payload, mais de rendre les flux traçables et exploitables.

**Livrable** : convention de log SOAP appliquée.

---

### 7. Propager l’identifiant de corrélation

Mettre en place un mécanisme simple de `correlationId`.

Recommandation :
- générer ou reprendre un `correlationId` à l’entrée HTTP ;
- le stocker dans le **MDC** ;
- le réutiliser dans les logs REST, sécurité, audit et intégration.

Si P1.005 a déjà introduit ce mécanisme, P1.007 doit le réutiliser.

**Livrable** : `correlationId` visible dans les logs.

---

### 8. Définir le format des logs structurés

Choisir une convention simple et stable.

Deux options réalistes :

#### Option A — texte structuré lisible
Exemple :
```text
event=REST_CALL correlationId=abc123 method=GET path=/api/v1/parkings status=200 durationMs=15 user=manager
```

#### Option B — JSON
À envisager plus tard si nécessaire.

Pour la démo, le format texte structuré est souvent suffisant.

**Livrable** : format de log défini et documenté.

---

### 9. Exposer les métriques techniques minimales

Activer les métriques techniques de base fournies par Actuator.

Cibles minimales :
- métriques JVM ;
- métriques HTTP serveur ;
- métriques datasource si disponibles ;
- compteurs / timers de base.

L’objectif est que ces métriques soient consultables localement.

**Livrable** : endpoint `/actuator/metrics` opérationnel.

---

### 10. Vérifier les métriques utiles en local

Identifier quelques métriques réellement utiles à vérifier :

- requêtes HTTP ;
- mémoire JVM ;
- threads ;
- datasource / connexions si exposées.

La tâche n’impose pas encore un dashboard, mais au moins une vérification locale manuelle doit être possible.

**Livrable** : liste minimale de métriques de contrôle.

---

### 11. Écrire les tests / vérifications de base

Prévoir au minimum :

- test ou vérification de disponibilité des endpoints Actuator utiles ;
- vérification que `health` remonte bien l’état base ;
- vérification que le `correlationId` apparaît dans les logs ou dans le MDC ;
- vérification qu’une métrique HTTP est visible après appel d’un endpoint.

**Livrable** : socle de vérification automatisé ou semi-automatisé.

---

### 12. Documenter l’usage

Créer une documentation courte expliquant :

- quels endpoints Actuator sont activés ;
- comment vérifier la santé de l’application ;
- comment lire les logs structurés ;
- comment vérifier les métriques en local.

**Livrable** : document d’exploitation local de base.

---

## Ordre conseillé de réalisation

1. Ajouter `spring-boot-starter-actuator`
2. Activer `health`, `info`, `metrics`
3. Vérifier la remontée de l’état base de données
4. Stabiliser la politique d’exposition locale
5. Définir le format des logs REST
6. Définir le format des logs SOAP
7. Brancher le `correlationId`
8. Vérifier les métriques disponibles
9. Écrire les tests / vérifications
10. Documenter

---

## Structure Java / config suggérée

```text
azurcarpark-boot
├── src/main/resources/
│   ├── application.yml
│   └── application-dev.yml
└── src/main/java/com/azurcarpark/demo/
    ├── web/
    │   └── CorrelationIdFilter
    └── config/
        └── ActuatorConfig
```

Structure indicative uniquement.

---

## Définition de terminé

La tâche P1.007 est terminée si :

- les endpoints Actuator utiles sont activés ;
- l’endpoint de santé distingue l’état applicatif et l’état de la base ;
- les logs REST et SOAP suivent une convention commune ;
- le `correlationId` est visible dans les logs ;
- les métriques techniques minimales sont visibles en local ;
- la documentation d’usage local existe.

---

## Recommandations de mise en œuvre

- rester minimaliste ;
- ne pas ouvrir trop d’endpoints Actuator ;
- privilégier des logs lisibles ;
- réutiliser le `correlationId` déjà introduit si disponible ;
- ne pas logguer d’informations sensibles ;
- documenter ce qui est réellement exploitable par l’équipe.

---

## Prochaine étape logique après P1.007

Une fois P1.007 terminé, la suite naturelle pourra être :

- enrichir les métriques métiers ;
- brancher une exposition Prometheus si nécessaire ;
- centraliser les logs ;
- ajouter des dashboards et de l’alerting.
