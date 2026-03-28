# Roadmap P1.003 — Gestion standardisée des erreurs API

## Objectif

Mettre en place une gestion d’erreurs API uniforme, exploitable et maintenable pour le projet **azurcarpark**.

Le résultat attendu est :

- un format standard de réponse d’erreur JSON ;
- un handler global pour les exceptions métier et techniques ;
- une normalisation des codes HTTP ;
- une journalisation technique cohérente, sans exposition d’informations sensibles dans les réponses API.

---

## Périmètre fonctionnel

La tâche P1.003 couvre :

- les erreurs de validation ;
- les conflits métier ;
- les accès refusés ;
- les ressources absentes ;
- les erreurs techniques non prévues.

La tâche ne couvre pas encore :

- l’internationalisation des messages ;
- la gestion avancée des corrélations distribuées ;
- la personnalisation fine des erreurs par client.

---

## Décision d’architecture

La stratégie retenue est la suivante :

- définir un **contrat JSON unique** pour toutes les erreurs API ;
- centraliser le traitement avec un **`@RestControllerAdvice`** ;
- utiliser des **exceptions métier explicites** ;
- réserver les détails techniques aux logs ;
- exposer au client un message clair, stable et non sensible.

---

## Roadmap détaillée

### 1. Définir le format standard des réponses d’erreur

Créer un modèle JSON unique pour toutes les erreurs.

Champs recommandés :

- `timestamp`
- `status`
- `error`
- `code`
- `message`
- `path`
- `details` (optionnel)
- `correlationId` (optionnel)

Exemple :

```json
{
  "timestamp": "2026-03-29T10:15:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "PARKING_CODE_ALREADY_EXISTS",
  "message": "Un parking avec ce code existe déjà.",
  "path": "/api/v1/parkings",
  "details": []
}
```

**Livrable** : `ApiErrorResponse`

---

### 2. Définir les catégories d’erreurs et leur mapping HTTP

Établir un mapping stable entre les catégories d’erreurs et les codes HTTP.

Mapping recommandé :

- validation fonctionnelle ou technique de requête → `400 Bad Request`
- conflit métier → `409 Conflict`
- accès refusé → `403 Forbidden`
- ressource absente → `404 Not Found`
- erreur technique non prévue → `500 Internal Server Error`

**Livrable** : tableau de référence des codes HTTP et des codes d’erreur applicatifs.

---

### 3. Créer les codes d’erreur applicatifs

Définir des codes stables, lisibles et exploitables.

Exemples :

- `VALIDATION_ERROR`
- `PARKING_CODE_ALREADY_EXISTS`
- `PARKING_NOT_FOUND`
- `ACCESS_DENIED`
- `INTERNAL_ERROR`

Ces codes doivent être utilisés dans :

- les réponses API ;
- les tests ;
- les logs ;
- la documentation technique.

**Livrable** : `ErrorCode` ou équivalent.

---

### 4. Créer les exceptions métier et techniques

Créer des exceptions dédiées pour éviter un traitement générique imprécis.

Minimum recommandé :

- `BusinessConflictException`
- `ResourceNotFoundException`
- `FunctionalValidationException`
- `TechnicalException`

Exceptions plus spécifiques possibles :

- `ParkingCodeAlreadyExistsException`
- `ParkingNotFoundException`

**Livrable** : package `exception` structuré.

---

### 5. Mettre en place le handler global

Créer une classe `GlobalExceptionHandler` annotée avec `@RestControllerAdvice`.

Elle doit traiter au minimum :

- les exceptions métier ;
- les exceptions de validation Spring ;
- les erreurs d’accès ;
- les exceptions techniques non prévues.

**Livrable** : `GlobalExceptionHandler`

---

### 6. Gérer proprement les erreurs de validation

Si les DTO REST utilisent `@Valid`, traiter au minimum :

- `MethodArgumentNotValidException`
- `ConstraintViolationException`

Le champ `details` doit contenir les erreurs de validation par champ.

Exemple :

```json
{
  "code": "VALIDATION_ERROR",
  "message": "La requête est invalide.",
  "details": [
    {
      "field": "code",
      "message": "ne doit pas être vide"
    },
    {
      "field": "name",
      "message": "ne doit pas être vide"
    }
  ]
}
```

**Livrable** : `ApiFieldError` ou structure équivalente.

---

### 7. Normaliser les messages exposés et les logs techniques

Règle à appliquer :

- le client reçoit un message fonctionnel, propre et stable ;
- les logs contiennent le détail technique ;
- aucune stacktrace brute ne doit être exposée dans la réponse JSON.

Exemple :

- réponse API : `Une erreur technique est survenue.`
- log serveur : exception complète + URI + méthode + code erreur

**Livrable** : conventions de logs pour les erreurs.

---

### 8. Intégrer la gestion des accès refusés

Prévoir explicitement la gestion des erreurs de sécurité.

À couvrir :

- `AccessDeniedException` → `403 Forbidden`

Le format de réponse doit rester identique aux autres erreurs API.

**Livrable** : gestion cohérente des accès refusés dans le handler global.

---

### 9. Écrire les tests

Écrire les tests minimums pour garantir le comportement.

Tests recommandés :

- requête invalide → `400`
- conflit métier → `409`
- ressource absente → `404`
- accès refusé → `403`
- erreur technique non prévue → `500`

Vérifier également :

- la présence du champ `code`
- la présence du champ `message`
- la cohérence du format JSON
- l’absence de détails sensibles dans la réponse

**Livrable** : tests du handler global.

---

## Ordre conseillé de réalisation

1. Créer `ApiErrorResponse`
2. Créer `ErrorCode`
3. Créer les exceptions métier et techniques
4. Créer `GlobalExceptionHandler`
5. Gérer les validations Spring
6. Gérer `AccessDeniedException`
7. Normaliser les logs
8. Écrire les tests
9. Mettre à jour la documentation

---

## Structure Java suggérée

```text
com.azurcarpark.demo.common.error
├── ApiErrorResponse
├── ApiFieldError
├── ErrorCode
├── GlobalExceptionHandler
└── exception
    ├── BusinessConflictException
    ├── ResourceNotFoundException
    ├── FunctionalValidationException
    └── TechnicalException
```

---

## Définition de terminé

La tâche P1.003 est terminée si :

- toutes les erreurs API utilisent un format JSON unique ;
- les validations retournent `400` avec détails ;
- les conflits métier retournent `409` ;
- les accès refusés retournent `403` ;
- les ressources absentes retournent `404` ;
- les erreurs techniques retournent `500` ;
- les logs contiennent le détail technique utile ;
- les réponses API n’exposent aucune information sensible ;
- les tests principaux passent.

---

## Recommandations de mise en œuvre

- garder les réponses d’erreur simples et stables ;
- ne pas exposer de stacktrace ;
- utiliser des codes d’erreur applicatifs réutilisables ;
- documenter le contrat d’erreur pour les futurs consommateurs REST ;
- rester cohérent avec les conventions du projet `azurcarpark`.

---

## Prochaine étape logique après P1.003

Une fois P1.003 terminé, la suite naturelle est :

- intégrer cette gestion d’erreurs dans le premier endpoint métier ;
- l’appliquer au cas d’usage `parking` ;
- réutiliser le même contrat pour tous les futurs modules REST.
