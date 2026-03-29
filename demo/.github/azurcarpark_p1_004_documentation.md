# Roadmap P1.004 — Configurer l’authentification et le socle d’autorisation

## Objectif

Mettre en place le socle de sécurité applicative du projet **azurcarpark** afin de :

- protéger les endpoints REST ;
- authentifier les consommateurs de l’API ;
- poser les premières règles d’autorisation ;
- préparer l’extension future vers des rôles et permissions métier plus fines ;
- intégrer proprement les réponses `401` et `403` avec le format d’erreur standard défini en **P1.003**.

---

## Contexte projet

Cette roadmap s’inscrit dans le contexte suivant :

- projet Java / Spring Boot / Maven multi-modules ;
- package racine : `com.azurcarpark.demo` ;
- module sécurité : `azurcarpark-securite` ;
- module d’assemblage : `azurcarpark-boot` ;
- API REST exposée par Spring Boot ;
- gestion des erreurs standardisée déjà mise en place en **P1.003** ;
- objectif démonstratif, avec recherche de simplicité, lisibilité et cohérence.

---

## Hypothèse de mise en œuvre recommandée

Pour une première version démonstrative, la solution la plus adaptée est :

- **Spring Security**
- authentification **HTTP Basic**
- utilisateurs en mémoire
- rôles simples
- autorisations basées sur les routes HTTP
- configuration stateless compatible API REST

Ce choix permet :

- une mise en œuvre rapide ;
- une bonne lisibilité ;
- des tests simples ;
- une évolution future possible vers JWT, OAuth2 ou authentification externalisée.

---

## Périmètre fonctionnel

### Inclus
- protection des routes REST ;
- authentification de base ;
- gestion des accès anonymes ;
- rôles applicatifs simples ;
- règles d’autorisation minimales ;
- réponses API cohérentes en `401` et `403` ;
- tests de sécurité de base.

### Exclu à ce stade
- JWT
- OAuth2 / OpenID Connect
- IAM externe
- gestion des permissions fines par action métier
- stockage des utilisateurs en base
- gestion des sessions complexes
- rotation de secrets et industrialisation avancée AWS

---

## Roadmap détaillée

### 1. Définir la stratégie de sécurité

Décider explicitement les choix de sécurité pour la V1.

Décisions recommandées :

- API REST sécurisée avec Spring Security ;
- authentification par **HTTP Basic** ;
- application **stateless** ;
- utilisateurs de démonstration en mémoire ;
- autorisations basées sur les rôles ;
- endpoints publics limités au strict nécessaire.

**Livrable** : décision d’architecture sécurité documentée.

---

### 2. Ajouter les dépendances de sécurité

Vérifier que le projet contient les dépendances nécessaires.

Minimum attendu :

- `spring-boot-starter-security`
- `spring-security-test` pour les tests

Ces dépendances doivent être placées de manière cohérente avec l’architecture multi-modules, en particulier entre :

- `azurcarpark-securite`
- `azurcarpark-boot`

**Livrable** : dépendances Maven sécurité en place.

---

### 3. Mettre en place la configuration Spring Security

Créer une configuration de sécurité centrale.

Éléments attendus :

- une classe de configuration sécurité ;
- un `SecurityFilterChain` ;
- désactivation de `formLogin` ;
- désactivation du mode non pertinent pour une API serveur-rendered ;
- configuration explicite des endpoints publics et protégés ;
- comportement cohérent pour une API REST.

Points recommandés :

- `csrf` désactivé pour la démo API REST si authentification Basic stateless ;
- `sessionCreationPolicy` alignée avec un mode sans session métier forte ;
- configuration propre et lisible.

**Livrable** : `SecurityConfig` ou équivalent.

---

### 4. Définir les routes publiques et protégées

Identifier les endpoints qui doivent être accessibles sans authentification.

Recommandation minimale :

#### Publics
- `/actuator/health`
- `/error` si nécessaire

#### Protégés
- `/api/**`

Vous pouvez également ouvrir temporairement certains endpoints techniques si nécessaire pour la démonstration, mais cela doit rester explicite.

**Livrable** : règles d’accès URL clairement définies.

---

### 5. Mettre en place les utilisateurs de démonstration

Créer un socle simple d’authentification avec des utilisateurs en mémoire.

Exemples de rôles possibles :

- `ADMIN`
- `MANAGER`
- `READONLY`

Exemples d’utilisateurs de démo :

- `admin`
- `manager`
- `readonly`

Il est recommandé d’utiliser :

- un `UserDetailsService` en mémoire ;
- un `PasswordEncoder` explicite ;
- des mots de passe de démonstration simples mais non codés en clair sans encodage.

**Livrable** : utilisateurs techniques de démonstration opérationnels.

---

### 6. Définir le socle d’autorisation

Poser les premières règles d’autorisation sur l’API.

Exemple de stratégie :

- `GET /api/v1/parkings/**` → `READONLY`, `MANAGER`, `ADMIN`
- `POST /api/v1/parkings` → `MANAGER`, `ADMIN`
- futurs endpoints d’administration → `ADMIN`

L’objectif est de :

- différencier lecture et écriture ;
- préparer une montée en finesse ultérieure ;
- garder des règles simples et lisibles.

**Livrable** : règles d’autorisation initiales.

---

### 7. Intégrer la sécurité avec le contrat d’erreur P1.003

Les erreurs de sécurité doivent être cohérentes avec le format standard du projet.

À couvrir :

- accès non authentifié → `401 Unauthorized`
- accès authentifié mais refusé → `403 Forbidden`

Le format de réponse doit rester homogène avec le contrat JSON d’erreur existant.

À prévoir :

- `AuthenticationEntryPoint` personnalisé si nécessaire ;
- `AccessDeniedHandler` personnalisé si nécessaire ;
- réutilisation du format d’erreur standardisé.

**Livrable** : gestion homogène des réponses `401` et `403`.

---

### 8. Journaliser correctement les événements de sécurité

Mettre en place une journalisation technique minimale sur les cas de sécurité.

À journaliser :

- échec d’authentification ;
- accès refusé ;
- endpoint demandé ;
- méthode HTTP ;
- utilisateur si identifié ;
- type d’erreur sécurité.

À éviter :

- exposition de mots de passe ;
- logs trop bavards ;
- détails sensibles dans les réponses API.

**Livrable** : conventions de logs sécurité.

---

### 9. Vérifier l’intégration multi-modules

S’assurer que l’architecture Maven reste cohérente.

Points à vérifier :

- `azurcarpark-securite` contient les composants de sécurité transverses ;
- `azurcarpark-boot` assemble correctement la configuration ;
- le scan Spring détecte les beans sécurité ;
- l’application démarre sans conflit de configuration.

**Livrable** : intégration sécurité validée dans le build global.

---

### 10. Écrire les tests de sécurité

Créer un premier socle de tests.

Tests recommandés :

#### Accès anonyme
- accès anonyme à un endpoint protégé → `401`

#### Accès authentifié sans rôle suffisant
- utilisateur `READONLY` sur un endpoint d’écriture → `403`

#### Accès autorisé
- utilisateur `MANAGER` ou `ADMIN` sur endpoint autorisé → `200` / `201`

#### Endpoint public
- accès sans authentification à `/actuator/health` → `200`

Outils recommandés :

- `MockMvc`
- `spring-security-test`

**Livrable** : tests automatiques de sécurité.

---

## Ordre conseillé de réalisation

1. Définir la stratégie de sécurité
2. Ajouter les dépendances Maven nécessaires
3. Créer la configuration Spring Security
4. Définir les routes publiques et protégées
5. Créer les utilisateurs en mémoire
6. Définir les règles d’autorisation
7. Brancher `401` / `403` sur le contrat P1.003
8. Ajouter les logs sécurité
9. Écrire les tests
10. Vérifier l’intégration Maven / Spring

---

## Structure Java suggérée

```text
com.azurcarpark.demo.securite
├── config
│   └── SecurityConfig
├── auth
│   ├── DemoUserDetailsService
│   └── SecurityUsersConfig
├── handler
│   ├── RestAuthenticationEntryPoint
│   └── RestAccessDeniedHandler
└── model
    └── SecurityRole
```

Cette structure est indicative. Vous pouvez l’adapter tant que :

- la configuration reste lisible ;
- la séparation des responsabilités est claire ;
- le module `azurcarpark-securite` reste un module transverse.

---

## Définition de terminé

La tâche P1.004 est terminée si :

- Spring Security est intégré au projet ;
- les endpoints REST protégés nécessitent une authentification ;
- l’authentification HTTP Basic fonctionne ;
- des utilisateurs de démonstration existent ;
- des rôles simples sont définis ;
- des règles d’autorisation différencient lecture et écriture ;
- les erreurs `401` et `403` respectent le format d’erreur standard ;
- les tests de sécurité principaux passent ;
- l’application démarre correctement avec la configuration sécurité active.

---

## Recommandations de mise en œuvre

- privilégier la simplicité pour la démo ;
- ne pas introduire JWT trop tôt ;
- garder la configuration centralisée ;
- utiliser des rôles lisibles ;
- réutiliser au maximum le contrat d’erreur de P1.003 ;
- documenter les utilisateurs de démonstration et leurs droits ;
- prévoir une trajectoire d’évolution vers un mécanisme plus robuste plus tard.

---

## Risques / points d’attention

- confusion entre authentification et autorisation ;
- configuration Spring Security trop permissive ;
- tests de sécurité absents ou incomplets ;
- gestion incohérente des `401` et `403` ;
- mots de passe de démonstration mal gérés ;
- endpoints publics trop larges.

---

## Prochaine étape logique après P1.004

Une fois P1.004 terminée, la suite naturelle pourra être :

- sécuriser finement les premiers endpoints métier ;
- brancher les règles de sécurité sur les cas d’usage `parking` ;
- préparer l’évolution vers une authentification plus industrialisable ;
- introduire des permissions métier plus fines si le besoin se confirme.
