# Architecture AWS — Java + MySQL conteneurisés
## 2 environnements : Intégration & Production

---

## Vue d'ensemble

```
GitHub (branche develop) ──► CodePipeline INT ──► CodeBuild ──► ECR ──► CodeDeploy ──► EC2 Intégration
GitHub (branche main)    ──► CodePipeline PROD ──► CodeBuild ──► ECR ──► [Approbation] ──► CodeDeploy ──► EC2 Prod
```

---

## 1. Composants AWS

### 1.1 Amazon ECR — Registry Docker

- Une seule registry partagée entre les deux environnements
- Deux tags d'image :
  - `develop` → utilisé par l'environnement d'intégration
  - `latest`  → utilisé par l'environnement de production
- Nettoyage automatique des anciennes images via lifecycle policy

### 1.2 AWS CodeBuild — Build de l'image

- Déclenché par CodePipeline
- Étapes exécutées :
  1. Login sur ECR
  2. `docker build` de l'application Java
  3. `docker push` vers ECR avec le bon tag (`develop` ou `latest`)
  4. Production des artefacts de déploiement (`appspec.yml`, scripts, `docker-compose`)
- Secrets lus depuis **SSM Parameter Store** (jamais en dur dans le code)
- Coût : **gratuit** jusqu'à 100 min/mois (free tier)

### 1.3 AWS CodeDeploy — Déploiement sur EC2

- Identifie les instances EC2 cibles via des **tags EC2** :
  - `Env=integration` → EC2 intégration
  - `Env=prod`        → EC2 prod
- Exécute les hooks de déploiement dans l'ordre :
  1. `ApplicationStop`  → `stop_server.sh` (arrêt des conteneurs)
  2. `ApplicationStart` → `start_integration.sh` ou `start_prod.sh`
- Agent CodeDeploy installé sur chaque EC2
- Coût : **gratuit** pour les déploiements sur EC2

### 1.4 AWS CodePipeline — Orchestration CI/CD

| Pipeline | Branche source | Stages |
|---|---|---|
| `myapp-integration` | `develop` | Source → Build → Deploy INT |
| `myapp-prod` | `main` | Source → Build → ⏸️ Approbation → Deploy PROD |

- L'étape **Approbation manuelle** sur le pipeline prod empêche tout déploiement non validé
- Coût : ~1€/mois par pipeline actif

### 1.5 EC2 — Serveurs d'application

| | Intégration | Production |
|---|---|---|
| Type d'instance | `t2.micro` | `t3.small` |
| Coût | **0€** (free tier 12 mois) | ~15€/mois |
| Tag EC2 | `Env=integration` | `Env=prod` |
| Conteneurs | App Java + MySQL | App Java + MySQL |
| Profil Spring | `integration` | `prod` |

Les données MySQL sont persistées dans un **volume Docker monté sur le disque EBS** de l'instance.

### 1.6 AWS SSM Parameter Store — Gestion des secrets

Tous les secrets sont stockés en tant que `SecureString` (chiffrés via KMS) :

| Paramètre | Environnement |
|---|---|
| `/myapp/integration/db_password` | Intégration |
| `/myapp/prod/db_password` | Production |

Les scripts de déploiement récupèrent ces valeurs au moment du déploiement via `aws ssm get-parameter --with-decryption`.

---

## 2. Rôles IAM

| Rôle | Attaché à | Permissions principales |
|---|---|---|
| `CodePipelineRole` | CodePipeline | Déclencher CodeBuild, CodeDeploy, accès S3 |
| `CodeBuildRole` | CodeBuild | Push ECR, lecture SSM, écriture CloudWatch Logs |
| `CodeDeployRole` | CodeDeploy | Lecture EC2, accès S3 artefacts |
| `EC2InstanceRole` | EC2 (les deux) | Pull ECR, lecture SSM, écriture CloudWatch Logs |

---

## 3. Flux de déploiement détaillé

### Environnement d'intégration

```
1. Développeur pousse sur la branche `develop`
2. CodePipeline (myapp-integration) se déclenche automatiquement
3. CodeBuild :
   - Clone le repo
   - docker build → image Java
   - docker push → ECR tag `develop`
   - Produit les artefacts (appspec.yml, scripts, docker-compose)
4. CodeDeploy (deployment group `integration`) :
   - Cible l'EC2 tagué Env=integration
   - Exécute stop_server.sh → docker-compose down
   - Exécute start_integration.sh :
       * Lit DB_PASSWORD depuis SSM
       * docker-compose pull (image develop)
       * docker-compose up -d (avec docker-compose.integration.yml)
5. Application disponible sur http://<ip-integration>:8080
```

### Environnement de production

```
1. Pull Request mergée sur la branche `main`
2. CodePipeline (myapp-prod) se déclenche automatiquement
3. CodeBuild :
   - docker build → image Java
   - docker push → ECR tag `latest`
4. ⏸️ Étape d'approbation manuelle :
   - Une notification est envoyée (SNS/email)
   - Un responsable valide ou rejette le déploiement dans la console AWS
5. CodeDeploy (deployment group `prod`) :
   - Cible l'EC2 tagué Env=prod
   - Exécute stop_server.sh → docker-compose down
   - Exécute start_prod.sh :
       * Lit DB_PASSWORD depuis SSM
       * docker-compose pull (image latest)
       * docker-compose up -d (avec docker-compose.prod.yml)
6. Application disponible sur http://<ip-prod>:8080
```

---

## 4. Structure du projet

```
demo/
├── Dockerfile                        # Build de l'image Java
├── docker-compose.yml                # Configuration de base (commune)
├── docker-compose.integration.yml    # Surcharge intégration
├── docker-compose.prod.yml           # Surcharge production
├── buildspec.yml                     # Instructions CodeBuild
├── appspec.yml                       # Instructions CodeDeploy
└── scripts/
    ├── stop_server.sh                # Arrêt des conteneurs
    ├── start_integration.sh          # Démarrage en intégration
    └── start_prod.sh                 # Démarrage en production
```

---

## 5. Sécurité réseau (Security Groups)

### EC2 Intégration & Prod

| Port | Protocole | Source | Raison |
|---|---|---|---|
| 22 | TCP | Votre IP uniquement | SSH administration |
| 8080 | TCP | 0.0.0.0/0 | Accès à l'application |
| 3306 | TCP | ❌ Fermé | MySQL interne uniquement |

Le port MySQL (3306) n'est **jamais exposé** vers l'extérieur. La communication entre le conteneur Java et MySQL se fait sur le réseau Docker interne.

---

## 6. Backups MySQL

Script cron à configurer sur chaque EC2 :

```bash
# Sauvegarde quotidienne à 2h du matin
0 2 * * * docker exec app-db-1 mysqldump -u root -p$DB_PASSWORD appdb \
  | gzip > /backups/appdb-$(date +%Y%m%d).sql.gz

# Envoi vers S3
0 3 * * * aws s3 cp /backups/ s3://mon-bucket-backups/mysql/ --recursive
```

---

## 7. Estimation des coûts

| Ressource | Intégration | Production | Total |
|---|---|---|---|
| EC2 | **0€** (free tier) | ~15€/mois | ~15€/mois |
| EBS (disque) | **0€** (free tier) | ~2€/mois | ~2€/mois |
| CodeBuild | **0€** (free tier) | **0€** (free tier) | **0€** |
| CodeDeploy | **0€** | **0€** | **0€** |
| CodePipeline | ~1€/mois | ~1€/mois | ~2€/mois |
| ECR | — | ~0.5€/mois | ~0.5€/mois |
| SSM Parameter Store | **0€** | **0€** | **0€** |
| **Total** | | | **~19.50€/mois** |

> Coût réduit à **~4.50€/mois** pendant les 12 premiers mois grâce au free tier AWS (EC2 + EBS intégration offerts).

---

## 8. Checklist de mise en place

- [ ] Créer les deux instances EC2 et les tagger (`Env=integration`, `Env=prod`)
- [ ] Installer l'agent CodeDeploy sur chaque EC2
- [ ] Attacher le rôle IAM `EC2InstanceRole` aux instances
- [ ] Créer le repository ECR
- [ ] Stocker les mots de passe dans SSM Parameter Store
- [ ] Créer les projets CodeBuild avec le rôle `CodeBuildRole`
- [ ] Créer l'application CodeDeploy et les deux deployment groups
- [ ] Créer les deux pipelines CodePipeline connectés à GitHub
- [ ] Ajouter les fichiers `buildspec.yml`, `appspec.yml` et `scripts/` au repo
- [ ] Tester un push sur `develop` → vérifier le déploiement intégration
- [ ] Tester un push sur `main` → valider l'approbation → vérifier la prod
- [ ] Configurer les backups MySQL + envoi S3
