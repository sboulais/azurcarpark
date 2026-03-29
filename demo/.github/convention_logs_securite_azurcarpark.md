# Convention de logs sécurité — azurcarpark

## 1. Objet

Ce document définit la convention de journalisation des événements liés à la sécurité pour le projet **azurcarpark**.

L’objectif est de rendre les logs :

- lisibles ;
- homogènes ;
- exploitables en diagnostic ;
- compatibles avec les besoins de supervision, d’audit technique et d’investigation ;
- non sensibles du point de vue de la sécurité et de la protection des données.

Cette convention s’applique aux événements de sécurité générés par :

- l’authentification ;
- l’autorisation ;
- les refus d’accès ;
- les erreurs de configuration sécurité ;
- les événements anormaux liés aux accès API.

---

## 2. Principes directeurs

Les logs de sécurité doivent respecter les principes suivants :

### 2.1 Lisibilité
Les messages doivent être simples, explicites et exploitables sans ambiguïté.

### 2.2 Homogénéité
Le même type d’événement doit être loggé selon le même format.

### 2.3 Séparation client / serveur
Les détails techniques complets doivent être présents dans les logs, mais ne doivent pas être exposés dans les réponses API.

### 2.4 Non-divulgation
Les logs ne doivent jamais contenir d’informations sensibles inutiles.

### 2.5 Traçabilité
Un événement de sécurité doit pouvoir être rapproché :
- d’un endpoint ;
- d’une méthode HTTP ;
- d’un utilisateur ou principal ;
- d’un code d’erreur ;
- d’un identifiant de corrélation si disponible.

---

## 3. Événements à journaliser

Les événements suivants doivent être journalisés.

### 3.1 Authentification réussie
Exemple :
- un utilisateur s’authentifie avec succès sur l’API.

### 3.2 Échec d’authentification
Exemple :
- identifiant inconnu ;
- mot de passe invalide ;
- entête Basic absente ou invalide.

### 3.3 Accès refusé
Exemple :
- utilisateur authentifié mais ne disposant pas du rôle requis.

### 3.4 Accès anonyme sur endpoint protégé
Exemple :
- appel non authentifié sur `/api/**`.

### 3.5 Erreurs techniques de sécurité
Exemple :
- erreur de configuration du filtre ;
- erreur inattendue dans la chaîne de sécurité ;
- comportement anormal lié aux composants Spring Security.

### 3.6 Événements de configuration sensibles
À journaliser avec modération :
- chargement du socle de sécurité ;
- activation des règles de sécurité ;
- démarrage de la configuration sécurité.

---

## 4. Niveaux de log recommandés

### INFO
À utiliser pour :
- authentification réussie ;
- démarrage de la configuration sécurité ;
- activation d’un mode de sécurité attendu.

### WARN
À utiliser pour :
- échec d’authentification ;
- accès refusé ;
- tentative d’accès anonyme sur endpoint protégé ;
- requête manifestement non autorisée ou incohérente.

### ERROR
À utiliser pour :
- erreur technique de sécurité ;
- exception inattendue dans la chaîne de sécurité ;
- défaillance d’un composant critique de sécurité.

### DEBUG
Réservé à :
- diagnostic ponctuel ;
- détail interne utile en investigation locale ;
- jamais activé durablement en production sans besoin réel.

---

## 5. Données minimales à inclure dans un log sécurité

Chaque log sécurité doit contenir autant que possible les éléments suivants :

- type d’événement ;
- code d’erreur applicatif ou code interne ;
- méthode HTTP ;
- URI ou path de la requête ;
- utilisateur ou principal si connu ;
- rôles si pertinent ;
- adresse IP ou source si disponible ;
- identifiant de corrélation si disponible ;
- résultat (`SUCCESS`, `DENIED`, `FAILED`) ;
- exception technique associée si nécessaire.

---

## 6. Format recommandé

Le format exact dépend du logger utilisé, mais le message doit suivre une structure stable.

Format recommandé :

```text
SECURITY_EVENT=<type> outcome=<résultat> method=<http_method> path=<uri> user=<user|anonymous> code=<error_code> correlationId=<id|n/a> message="<message>"
```

Exemple :

```text
SECURITY_EVENT=AUTHENTICATION_FAILURE outcome=FAILED method=GET path=/api/v1/parkings user=anonymous code=UNAUTHORIZED correlationId=n/a message="Accès non authentifié à un endpoint protégé"
```

---

## 7. Types d’événements recommandés

Les types d’événements suivants sont recommandés :

- `AUTHENTICATION_SUCCESS`
- `AUTHENTICATION_FAILURE`
- `ACCESS_DENIED`
- `UNAUTHORIZED_ACCESS`
- `SECURITY_CONFIGURATION`
- `SECURITY_TECHNICAL_ERROR`

Ces libellés doivent rester stables dans le temps pour faciliter :
- la recherche dans les logs ;
- le diagnostic ;
- la supervision ;
- les filtres Kibana / CloudWatch / Grafana à venir.

---

## 8. Messages recommandés par cas d’usage

### 8.1 Authentification réussie
Niveau : `INFO`

Exemple :

```text
SECURITY_EVENT=AUTHENTICATION_SUCCESS outcome=SUCCESS method=POST path=/api/v1/parkings user=manager code=AUTH_OK correlationId=n/a message="Authentification réussie"
```

### 8.2 Accès anonyme à un endpoint protégé
Niveau : `WARN`

Exemple :

```text
SECURITY_EVENT=UNAUTHORIZED_ACCESS outcome=FAILED method=GET path=/api/v1/parkings user=anonymous code=UNAUTHORIZED correlationId=n/a message="Accès non authentifié à un endpoint protégé"
```

### 8.3 Accès refusé à un utilisateur authentifié
Niveau : `WARN`

Exemple :

```text
SECURITY_EVENT=ACCESS_DENIED outcome=DENIED method=POST path=/api/v1/parkings user=readonly code=ACCESS_DENIED correlationId=n/a message="Droits insuffisants pour accéder à la ressource"
```

### 8.4 Erreur technique dans la chaîne de sécurité
Niveau : `ERROR`

Exemple :

```text
SECURITY_EVENT=SECURITY_TECHNICAL_ERROR outcome=FAILED method=GET path=/api/v1/parkings user=manager code=INTERNAL_ERROR correlationId=n/a message="Erreur technique dans le traitement de la sécurité"
```

---

## 9. Informations interdites dans les logs

Les informations suivantes ne doivent jamais être loggées :

- mot de passe en clair ;
- header `Authorization` complet ;
- secret, token, clé API brute ;
- stacktrace complète en `INFO` ou `WARN` ;
- données personnelles non nécessaires ;
- contenu intégral de requêtes sensibles sans justification.

### Règle spécifique
En cas d’authentification HTTP Basic :

- ne jamais logguer la valeur complète du header `Authorization` ;
- ne jamais logguer les credentials décodés.

---

## 10. Lien avec les réponses API

Les logs sécurité et les réponses API doivent être cohérents, mais distincts.

### Réponse API
Elle doit rester :
- simple ;
- stable ;
- non sensible.

Exemples :
- `401` → message fonctionnel court
- `403` → `Accès refusé.`

### Log serveur
Il peut contenir :
- le détail technique ;
- le contexte de sécurité ;
- l’utilisateur ;
- la route ;
- l’exception éventuelle.

Le client ne doit jamais recevoir le détail technique exact journalisé côté serveur.

---

## 11. Corrélation et traçabilité

Si un identifiant de corrélation existe dans le projet, il doit être repris dans les logs sécurité.

Nom recommandé :
- `correlationId`

Si le projet introduit plus tard un filtre de corrélation HTTP, cette convention devra être réutilisée telle quelle.

En l’absence d’identifiant :
- utiliser `n/a`
- ou omettre explicitement le champ selon la convention de log choisie.

---

## 12. Emplacement recommandé de la journalisation

Les logs sécurité doivent être émis aux endroits appropriés :

- `AuthenticationEntryPoint` personnalisé ;
- `AccessDeniedHandler` personnalisé ;
- configuration ou filtres de sécurité si nécessaire ;
- composants d’authentification si un `UserDetailsService` spécifique est introduit.

Il faut éviter :

- de dupliquer plusieurs fois le même log pour un même événement ;
- de journaliser un refus à plusieurs niveaux sans valeur ajoutée.

---

## 13. Exemples de mapping niveau / événement

| Événement | Niveau recommandé | Journaliser ? |
|---|---|---|
| Authentification réussie | INFO | Oui |
| Accès anonyme sur endpoint protégé | WARN | Oui |
| Accès refusé | WARN | Oui |
| Erreur technique sécurité | ERROR | Oui |
| Chargement de la configuration sécurité | INFO | Oui |
| Détail bas niveau du framework | DEBUG | Seulement en diagnostic |

---

## 14. Règles de mise en œuvre

Les règles suivantes doivent être respectées dans le code :

- utiliser un logger par classe ;
- centraliser les logs sécurité dans les composants sécurité ;
- ne pas logguer deux fois le même événement sans besoin ;
- harmoniser les messages ;
- utiliser les mêmes types d’événements ;
- relier les logs aux codes d’erreur applicatifs quand c’est possible.

---

## 15. Exemples de bonnes pratiques

### Bonne pratique
```text
SECURITY_EVENT=ACCESS_DENIED outcome=DENIED method=POST path=/api/v1/parkings user=readonly code=ACCESS_DENIED correlationId=n/a message="Droits insuffisants pour accéder à la ressource"
```

### Mauvaise pratique
```text
Erreur de sécurité !!!
```

### Mauvaise pratique
```text
Authorization header = Basic YWRtaW46YWRtaW4=
```

### Mauvaise pratique
```text
Mot de passe incorrect pour utilisateur admin : admin123
```

---

## 16. Définition de terminé pour la convention

La convention est considérée comme appliquée si :

- les événements `401` et `403` sont loggés de manière homogène ;
- les logs contiennent le contexte utile ;
- aucun secret n’est journalisé ;
- les niveaux `INFO`, `WARN` et `ERROR` sont utilisés correctement ;
- les réponses API restent non sensibles ;
- les composants sécurité utilisent une convention commune.

---

## 17. Conclusion

La présente convention vise à fournir un cadre simple, cohérent et réutilisable pour les logs de sécurité du projet **azurcarpark**.

Elle doit permettre :

- un diagnostic rapide ;
- une bonne lisibilité ;
- une réduction du risque de fuite d’informations sensibles ;
- une cohérence avec le socle d’authentification et d’autorisation de **P1.004** ;
- une base exploitable pour les futures phases d’industrialisation.
