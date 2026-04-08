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
  - `ENV=integration` → EC2 intégration
  - `ENV=prod`        → EC2 prod
- Exécute les hooks de déploiement dans l'ordre :
  1. `ApplicationStop`  → `stop_server.sh` (arrêt des conteneurs)
  2. `ApplicationStart` → `start_app.sh` (détecte l'env via tag `ENV`, délègue à `start_integration.sh` ou `start_prod.sh`)
  3. `ValidateService`  → `validate_service.sh` (poll `/actuator/health` — rollback automatique si KO)
- Agent CodeDeploy installé sur chaque EC2
- Coût : **gratuit** pour les déploiements sur EC2

Commandes pour installer l'agent CodeDeploy sur une instance EC2 Amazon Linux :
```
$ sudo yum update
$ sudo yum install ruby
$ sudo yum install wget
$ cd /opt
$ sudo wget https://aws-codedeploy-eu-west-3.s3.eu-west-3.amazonaws.com/latest/install
$ sudo chmod +x ./install
$ sudo ./install auto
$ systemctl status codedeploy-agent
```

### 1.4 AWS CodePipeline — Orchestration CI/CD

| Pipeline | Branche source | Stages |
|---|---|---|
| `myapp-integration` | `develop` | Source → Build → Deploy INT |
| `myapp-prod` | `main` | Source → Build → ⏸️ Approbation → Deploy PROD |

- L'étape **Approbation manuelle** sur le pipeline prod empêche tout déploiement non validé
- Coût : ~1€/mois par pipeline actif

### 1.5 EC2 — Serveurs d'application

| | Intégration       | Production |
|---|-------------------|---|
| Type d'instance | Spot EC2          | `t3.small` |
| Coût | ~$0,023/heure     | ~15€/mois |
| Tag EC2 | `ENV=integration` | `ENV=prod` |
| Conteneurs | App Java + MySQL + Flyway (one-shot) | App Java + MySQL + Flyway (one-shot) |
| Profil Spring | `integration`     | `prod` |

#### 1.5.1 Création des instances EC2
Dans AWS EC2, faire une demande spot avec les paramètres suivant :
  - Choisir un AMI Amazon Linux
  - Paire de clés : acp-key-pair
  - Groupe de sécurité : anywhere-ssh-web-security-group
  - Capacité cible : 2 instances
  - vCPU max = 1 et Mémoire max = 2 Gio
  - Laisser les autres paramètres avec la valeur par défaut et cliquer sur LANCEMENT.

Exécuter les commandes dans la console AWS :
```
$ aws ec2 create-tags --resources {id de l'instance} --tags Key=ENV,Value="integration"
$ aws ec2 modify-instance-metadata-options --instance-id {id de l'instance} --instance-metadata-tags enabled
```

Installation de Docker Compose sur Amazon Linux :
```
$ uname -m (vérifier la version du processeur)
$ sudo curl -SL https://github.com/docker/compose/releases/download/v5.1.1/docker-compose-linux-aarch64 -o /usr/local/bin/docker-compose
$ sudo chmod +x /usr/local/bin/docker-compose
$ docker-compose --version
```
Lien vers de dépôt GitHub : https://github.com/docker/compose/releases

Les données MySQL sont persistées dans un **volume Docker monté sur le disque EBS** de l'instance.

### 1.6 Gestion des secrets dans AWS Systems Manager

Tous les secrets sont stockés en tant que `SecureString` (chiffrés via KMS) :

| Paramètre | Environnement |
|---|---|
| `/azurcarpark/integration/db_password` | Intégration |
| `/azurcarpark/prod/db_password` | Production |

Les scripts de déploiement récupèrent ces valeurs au moment du déploiement via `aws ssm get-parameter --with-decryption`.

---

## 2. Rôles IAM

| Rôle | Attaché à | Permissions principales |
|---|---|---|
| `CodePipelineRole` | CodePipeline | Déclencher CodeBuild/CodeDeploy, accès S3 artefacts, `iam:PassRole`, `codestar-connections:UseConnection`, `sns:Publish` (approbation) |
| `CodeBuildRole` | CodeBuild | Push ECR (login + push layers), lecture S3 artefacts, écriture CloudWatch Logs |
| `CodeDeployRole` | CodeDeploy | `ec2:DescribeInstances`, `ec2:DescribeTags`, lecture S3 artefacts |
| `EC2InstanceRole` | EC2 (les deux) | Pull ECR, `ssm:GetParameter` sur `/azurcarpark/*`, `ec2:DescribeTags` (fallback tag `ENV`), `sts:GetCallerIdentity`, écriture CloudWatch Logs |

### Détail des permissions par rôle

**`CodePipelineRole`**
```
codebuild:StartBuild, codebuild:BatchGetBuilds
codedeploy:CreateDeployment, codedeploy:GetDeployment,
  codedeploy:GetDeploymentConfig, codedeploy:RegisterApplicationRevision
s3:GetObject, s3:PutObject, s3:GetBucketVersioning
iam:PassRole                            ← passer CodeBuildRole et CodeDeployRole
codestar-connections:UseConnection      ← connexion GitHub source
sns:Publish                             ← notifications approbation manuelle (pipeline prod)
```

**`CodeBuildRole`**
```
ecr:GetAuthorizationToken
ecr:BatchCheckLayerAvailability, ecr:GetDownloadUrlForLayer, ecr:BatchGetImage
ecr:PutImage, ecr:InitiateLayerUpload, ecr:UploadLayerPart, ecr:CompleteLayerUpload
s3:GetObject, s3:PutObject              ← artefacts pipeline
logs:CreateLogGroup, logs:CreateLogStream, logs:PutLogEvents
```

**`CodeDeployRole`**
```
ec2:DescribeInstances, ec2:DescribeTags ← ciblage des instances par tag ENV
s3:GetObject, s3:GetObjectVersion       ← téléchargement des artefacts
```

**`EC2InstanceRole`**
```
ecr:GetAuthorizationToken
ecr:BatchGetImage, ecr:GetDownloadUrlForLayer   ← docker pull
ssm:GetParameter                                ← /azurcarpark/integration/* et /azurcarpark/prod/*
ec2:DescribeTags                                ← fallback lecture tag ENV dans start_app.sh
sts:GetCallerIdentity                           ← calcul ECR_REGISTRY dans les scripts de démarrage
logs:CreateLogGroup, logs:CreateLogStream, logs:PutLogEvents
```

> ⚠️ L'option **"Allow instance metadata tags"** doit être activée sur chaque instance EC2 pour que `start_app.sh` puisse lire le tag `ENV` via IMDSv2 sans passer par l'API `ec2:DescribeTags`. Les deux mécanismes sont implémentés (IMDSv2 en priorité, API EC2 en fallback).

---

## 3. Flux de déploiement détaillé

### Environnement d'intégration

```
1. Développeur pousse sur la branche `develop`
2. CodePipeline (myapp-integration) se déclenche automatiquement
3. CodeBuild :
   - Clone le repo
   - docker build → image Java (linux/arm64)
   - docker push → ECR tag `develop`
   - Produit les artefacts (appspec.yml, scripts, docker-compose, scripts SQL Flyway)
4. CodeDeploy (deployment group `integration`) :
   - Cible l'EC2 tagué ENV=integration
   - Exécute stop_server.sh → arrêt de azurcarpark-app, suppression de azurcarpark-flyway, arrêt de azurcarpark-db
   - Exécute start_app.sh → lit le tag ENV → délègue à start_integration.sh :
       * Lit DB_PASSWORD depuis SSM (/azurcarpark/integration/db_password)
       * docker-compose pull (image develop + flyway/flyway)
       * docker-compose up -d (avec docker-compose.integration.yml) :
           1. azurcarpark-db démarre et attend d'être healthy
           2. azurcarpark-flyway (flyway/flyway) applique les migrations SQL puis s'arrête (exit 0)
           3. azurcarpark-app démarre uniquement après la complétion de Flyway
   - Exécute validate_service.sh → poll /actuator/health (max 120s)
5. Application disponible sur http://<ip-integration>:8080
```

### Environnement de production

```
1. Pull Request mergée sur la branche `main`
2. CodePipeline (myapp-prod) se déclenche automatiquement
3. CodeBuild :
   - docker build → image Java (linux/arm64)
   - docker push → ECR tag `latest`
4. ⏸️ Étape d'approbation manuelle :
   - Une notification est envoyée (SNS/email)
   - Un responsable valide ou rejette le déploiement dans la console AWS
5. CodeDeploy (deployment group `prod`) :
   - Cible l'EC2 tagué ENV=prod
   - Exécute stop_server.sh → arrêt de azurcarpark-app, suppression de azurcarpark-flyway, arrêt de azurcarpark-db
   - Exécute start_app.sh → lit le tag ENV → délègue à start_prod.sh :
       * Lit DB_PASSWORD depuis SSM (/azurcarpark/prod/db_password)
       * docker-compose pull (image latest + flyway/flyway)
       * docker-compose up -d (avec docker-compose.prod.yml) :
           1. azurcarpark-db démarre et attend d'être healthy
           2. azurcarpark-flyway (flyway/flyway) applique les migrations SQL puis s'arrête (exit 0)
           3. azurcarpark-app démarre uniquement après la complétion de Flyway
   - Exécute validate_service.sh → poll /actuator/health (max 120s)
6. Application disponible sur http://<ip-prod>:8080
```

---

## 4. Structure du projet

```
demo/
├── Dockerfile                        # Image runtime Java (eclipse-temurin:21-jre-alpine)
├── docker-compose.yml                # Configuration de base (commune — ne pas utiliser seul)
├── docker-compose.integration.yml    # Surcharge intégration (tag develop)
├── docker-compose.prod.yml           # Surcharge production (tag latest, limites mémoire)
├── buildspec.yml                     # Instructions CodeBuild
├── appspec.yml                       # Instructions CodeDeploy
└── scripts/
    ├── stop_server.sh                # Arrêt des conteneurs (ApplicationStop)
    ├── start_app.sh                  # Dispatcher : lit tag ENV → délègue (ApplicationStart)
    ├── start_integration.sh          # Démarrage environnement intégration
    ├── start_prod.sh                 # Démarrage environnement production
    └── validate_service.sh           # Poll /actuator/health (ValidateService)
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

- [ ] Créer les deux instances EC2 et les tagger (`ENV=integration`, `ENV=prod`)
- [ ] Activer l'option **"Allow instance metadata tags"** sur chaque instance EC2
- [ ] Installer l'agent CodeDeploy sur chaque EC2
- [ ] Attacher le rôle IAM `EC2InstanceRole` aux instances
- [ ] Créer le repository ECR
- [ ] Stocker les mots de passe dans SSM Parameter Store (`/azurcarpark/integration/db_password`, `/azurcarpark/prod/db_password`)
- [ ] Créer les projets CodeBuild avec le rôle `CodeBuildRole`
- [ ] Créer l'application CodeDeploy et les deux deployment groups
- [ ] Créer les deux pipelines CodePipeline connectés à GitHub
- [ ] Ajouter les fichiers `buildspec.yml`, `appspec.yml` et `scripts/` au repo
- [ ] Tester un push sur `develop` → vérifier le déploiement intégration
- [ ] Tester un push sur `main` → valider l'approbation → vérifier la prod
- [ ] Configurer les backups MySQL + envoi S3

## 9. Troubleshooting

Vérifier la version du cli AWS (depuis une instances EC2) :
```
$ aws --version
```

Vérifier le service CodeDeploy des instances EC2 :
```
$ sudo systemctl status codedeploy-agent
```

Logs de l'agent CodeDeploy (depuis une instances EC2) :
```
$ sudo tail -f /var/log/aws/codedeploy-agent/codedeploy-agent.log
```

Vérifier Docker :
```
$ docker --version
$ groups ec2-user (l'utilisateur doit appartenir au groupe Docker)
```

Vérifier les logs Flyway (migrations) :
```
$ docker logs azurcarpark-flyway
```

Vérifier les logs de l'application :
```
$ docker logs azurcarpark-app
$ docker logs -f azurcarpark-app (suivi en temps réel)
```

Lister l'état de tous les conteneurs (y compris les arrêtés) :
```
$ docker ps -a --filter "name=azurcarpark"
```
