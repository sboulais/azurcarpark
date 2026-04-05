#!/bin/bash
# =============================================================
# start_prod.sh — Démarrage de l'environnement de production
#
# Prérequis IAM (EC2InstanceRole) :
#   - ssm:GetParameter sur /azurcarpark/prod/*
#   - ecr:GetAuthorizationToken + ecr:BatchGetImage + ecr:GetDownloadUrlForLayer
# =============================================================
set -euo pipefail

echo "[start_prod] Démarrage de l'environnement de production..."

# --- Récupération de la région depuis les métadonnées EC2 ---
TOKEN=$(curl -s -X PUT "http://169.254.169.254/latest/api/token" \
  -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
REGION=$(curl -s \
  -H "X-aws-ec2-metadata-token: ${TOKEN}" \
  "http://169.254.169.254/latest/meta-data/placement/region")

# --- Lecture du mot de passe depuis SSM Parameter Store ---
echo "[start_prod] Lecture du secret SSM /azurcarpark/prod/db_password..."
DB_PASSWORD=$(aws ssm get-parameter \
  --region "${REGION}" \
  --name "/azurcarpark/prod/db_password" \
  --with-decryption \
  --query "Parameter.Value" \
  --output text)

# --- Construction du registre ECR ---
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
ECR_REGISTRY="${ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com"

# --- Connexion à ECR ---
echo "[start_prod] Connexion à ECR..."
aws ecr get-login-password --region "${REGION}" \
  | docker login --username AWS --password-stdin "${ECR_REGISTRY}"

# --- Création du répertoire de données MySQL sur EBS ---
DATA_DIR="/data/mysql/prod"
mkdir -p "${DATA_DIR}"
echo "[start_prod] Répertoire MySQL : ${DATA_DIR}"

# --- Export des variables pour docker-compose ---
export ECR_REGISTRY
export IMAGE_TAG="latest"
export DB_PASSWORD
export SPRING_PROFILES_ACTIVE="prod"
export DATA_DIR

# --- Démarrage des conteneurs ---
echo "[start_prod] Pull de l'image et démarrage des conteneurs..."
cd /home/ec2-user/azurcarpark

docker-compose \
  -f docker-compose.yml \
  -f docker-compose.prod.yml \
  pull

docker-compose \
  -f docker-compose.yml \
  -f docker-compose.prod.yml \
  up -d

echo "[start_prod] Environnement de production démarré."

