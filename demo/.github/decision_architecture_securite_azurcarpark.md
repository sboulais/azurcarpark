# Décision d’architecture sécurité — azurcarpark

## 1. Objet

Ce document formalise la décision d’architecture sécurité retenue pour la phase **P1.004** du projet **azurcarpark**.

L’objectif de cette phase est de mettre en place un **socle de sécurité simple, cohérent et démonstratif** permettant de :

- protéger les endpoints REST ;
- authentifier les consommateurs de l’API ;
- poser les premières règles d’autorisation ;
- garantir des réponses homogènes en cas d’accès non autorisé ou interdit ;
- préparer une évolution ultérieure vers un mécanisme de sécurité plus avancé.

---

## 2. Contexte

Le projet **azurcarpark** est une application métier Java / Spring Boot structurée en **Maven multi-modules**, avec :

- package racine : `com.azurcarpark.demo`
- module de sécurité transverse : `azurcarpark-securite`
- module d’assemblage applicatif : `azurcarpark-boot`
- API REST exposée par Spring Boot
- base de données MySQL
- migrations gérées par **Flyway via Maven**
- format standardisé de gestion d’erreurs déjà mis en place en **P1.003**

Dans ce contexte, la sécurité doit rester :

- simple à comprendre ;
- rapide à mettre en œuvre ;
- testable ;
- cohérente avec une API REST ;
- suffisamment propre pour évoluer plus tard.

---

## 3. Décision retenue

La décision retenue pour la V1 est la suivante :

- utilisation de **Spring Security** ;
- authentification par **HTTP Basic** ;
- configuration **stateless** adaptée à une API REST ;
- utilisateurs de démonstration **en mémoire** ;
- autorisations fondées sur des **rôles simples** ;
- contrôle d’accès principalement au niveau des **routes HTTP** ;
- gestion des erreurs `401` et `403` intégrée au contrat standard défini en P1.003.

---

## 4. Choix techniques retenus

### 4.1 Mécanisme d’authentification

Le mécanisme d’authentification retenu est **HTTP Basic**.

Ce choix est motivé par les éléments suivants :

- simplicité de mise en œuvre ;
- bonne intégration native avec Spring Security ;
- lisibilité pour une démonstration ;
- facilité de test avec `MockMvc`, Postman, curl ou Swagger ;
- faible coût d’entrée technique.

Ce mécanisme n’est pas considéré comme la cible finale d’industrialisation à long terme, mais comme une solution adaptée à la phase actuelle du projet.

---

### 4.2 Gestion des utilisateurs

Les utilisateurs sont gérés **en mémoire** pour cette phase.

Des utilisateurs techniques de démonstration seront définis avec des rôles simples, par exemple :

- `ADMIN`
- `MANAGER`
- `READONLY`

Cette approche est retenue pour :

- éviter d’introduire trop tôt une persistance sécurité en base ;
- simplifier les tests ;
- permettre une démonstration rapide ;
- séparer le socle de sécurité des futures décisions IAM.

---

### 4.3 Gestion des autorisations

Le socle d’autorisation repose sur :

- des **rôles applicatifs simples** ;
- des règles d’accès définies par endpoint et méthode HTTP ;
- une différenciation minimale entre lecture et écriture.

Exemples de stratégie visée :

- `GET /api/**` accessible à `READONLY`, `MANAGER`, `ADMIN`
- `POST /api/**` accessible à `MANAGER`, `ADMIN`
- endpoints d’administration réservés à `ADMIN`

Cette approche est suffisante pour poser un premier cadre sans introduire trop tôt une gestion fine des permissions.

---

### 4.4 Nature stateless de l’API

L’API est conçue comme une API **stateless**.

Conséquences :

- pas de session applicative métier conservée côté serveur ;
- sécurité adaptée à un usage API REST ;
- configuration Spring Security orientée service backend ;
- simplification du comportement global.

---

### 4.5 Endpoints publics et protégés

Le principe retenu est :

- **tout endpoint REST métier est protégé par défaut**
- seuls quelques endpoints techniques sont laissés publics

Exemples d’endpoints publics :

- `/actuator/health`
- éventuellement `/error`

Exemples d’endpoints protégés :

- `/api/**`

Ce principe réduit le risque d’exposition involontaire d’un endpoint métier.

---

### 4.6 Gestion des erreurs de sécurité

Les erreurs de sécurité doivent être alignées avec le format standard du projet.

Les règles retenues sont :

- accès non authentifié → `401 Unauthorized`
- accès authentifié mais non autorisé → `403 Forbidden`

Les réponses doivent :

- respecter le contrat JSON standard défini en P1.003 ;
- ne pas exposer d’information sensible ;
- rester lisibles et stables.

Le détail technique doit être réservé aux logs.

---

## 5. Alternatives étudiées

### 5.1 JWT

L’utilisation de JWT a été envisagée.

Elle n’est pas retenue à ce stade car elle introduit :

- une complexité supérieure ;
- de nouveaux sujets de conception (signature, expiration, renouvellement, portage des claims) ;
- un coût de mise en œuvre inutile pour la phase démonstrative.

JWT reste une option d’évolution future.

---

### 5.2 OAuth2 / OpenID Connect

Cette solution n’est pas retenue pour la V1 car elle nécessite :

- un fournisseur d’identité ;
- une configuration plus lourde ;
- des arbitrages d’architecture prématurés au regard du périmètre actuel.

Elle pourra être réévaluée dans une phase ultérieure.

---

### 5.3 Utilisateurs en base de données

Le stockage des utilisateurs et rôles en base n’est pas retenu pour la phase actuelle.

Ce choix est différé afin de :

- limiter le périmètre de P1.004 ;
- concentrer l’effort sur le socle d’authentification / autorisation ;
- garder une mise en œuvre simple et démontrable.

---

## 6. Justification de la décision

La décision retenue est motivée par les critères suivants :

### Simplicité
La solution doit être rapidement implémentable et compréhensible par l’équipe.

### Cohérence
Le choix doit être cohérent avec une API REST Spring Boot.

### Testabilité
La sécurité doit être testable facilement en unitaires et en tests web.

### Progressivité
Le mécanisme retenu doit permettre une évolution future sans remettre en cause l’architecture générale.

### Démonstrabilité
Le dispositif doit être facile à présenter et à faire fonctionner dans un contexte de démonstration.

---

## 7. Impacts sur l’architecture du projet

### Module concerné
Le socle de sécurité sera principalement porté par :

- `azurcarpark-securite`

et assemblé dans :

- `azurcarpark-boot`

### Composants attendus
Les composants suivants sont attendus :

- configuration Spring Security
- `SecurityFilterChain`
- `UserDetailsService` en mémoire
- `PasswordEncoder`
- gestionnaires de réponses `401` / `403`
- rôles applicatifs
- tests de sécurité

### Dépendances attendues
Le projet devra inclure au minimum :

- `spring-boot-starter-security`
- `spring-security-test`

---

## 8. Règles de mise en œuvre

Les règles suivantes devront être respectées :

- ne pas exposer les endpoints métier sans authentification ;
- documenter les utilisateurs de démonstration et leurs rôles ;
- ne pas exposer de stacktrace ou d’information sensible dans les réponses d’erreur ;
- conserver les détails techniques dans les logs ;
- garder une configuration lisible et centralisée ;
- rester cohérent avec le contrat d’erreur standard du projet.

---

## 9. Risques connus

Les principaux risques identifiés sont :

- confusion entre authentification et autorisation ;
- endpoints involontairement laissés publics ;
- gestion incohérente des `401` et `403` ;
- dérive vers une configuration Spring Security trop complexe pour la démo ;
- mots de passe de démonstration mal gérés ou mal documentés.

Ces risques seront limités par :

- une configuration explicite ;
- des tests de sécurité ciblés ;
- une documentation courte et claire.

---

## 10. Évolution envisagée

Cette décision n’a pas vocation à figer définitivement la sécurité cible du projet.

Évolutions possibles à moyen terme :

- remplacement de HTTP Basic par JWT ;
- intégration avec un fournisseur d’identité ;
- stockage des utilisateurs et rôles en base ;
- permissions plus fines au niveau métier ;
- audit sécurité plus avancé ;
- externalisation des secrets.

---

## 11. Conclusion

Pour la phase **P1.004**, la décision d’architecture sécurité retenue est :

- **Spring Security**
- **HTTP Basic**
- **utilisateurs en mémoire**
- **rôles simples**
- **API REST protégée par défaut**
- **gestion standardisée des erreurs `401` / `403`**

Cette décision constitue un compromis adapté entre simplicité, cohérence, rapidité d’exécution et capacité d’évolution.

Elle est jugée suffisante pour établir un socle de sécurité crédible dans le cadre actuel du projet **azurcarpark**.
