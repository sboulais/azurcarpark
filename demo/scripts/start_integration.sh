#!/bin/bash
# =============================================================
# start_integration.sh — Démarrage de l'environnement d'intégration
#
# Prérequis IAM (EC2InstanceRole) :
#   - ssm:GetParameter sur /azurcarpark/integration/*
#   - ecr:GetAuthorizationToken + ecr:BatchGetImage + ecr:GetDownloadUrlForLayer
# =============================================================
set -euo pipefail

echo "[start_integration] Démarrage de l'environnement d'intégration..."

# --- Récupération de la région depuis les métadonnées EC2 ---
TOKEN=$(curl -s -X PUT "http://169.254.169.254/latest/api/token" \
  -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
REGION=$(curl -s \
  -H "X-aws-ec2-metadata-token: ${TOKEN}" \
  "http://169.254.169.254/latest/meta-data/placement/region")

# --- Lecture du mot de passe depuis SSM Parameter Store ---
echo "[start_integration] Lecture du secret SSM /azurcarpark/integration/db_password..."
DB_PASSWORD=$(aws ssm get-parameter \
  --region "${REGION}" \
  --name "/azurcarpark/integration/db_password" \
  --with-decryption \
  --query "Parameter.Value" \
  --output text)

# --- Construction du registre ECR ---
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
ECR_REGISTRY="${ACCOUNT_ID}.dkr.ecr.${REGION}.amazonaws.com"

# --- Connexion à ECR ---
echo "[start_integration] Connexion à ECR..."
aws ecr get-login-password --region "${REGION}" \
  | docker login --username AWS --password-stdin "${ECR_REGISTRY}"

# --- Création du répertoire de données MySQL sur EBS ---
DATA_DIR="/data/mysql/integration"
sudo mkdir -p "${DATA_DIR}"
sudo chown -R ec2-user:ec2-user /data
echo "[start_integration] Répertoire MySQL : ${DATA_DIR}"

# --- Export des variables pour docker-compose ---
export ECR_REGISTRY
export IMAGE_TAG="develop"
export DB_PASSWORD
export SPRING_PROFILES_ACTIVE="integration"
export DATA_DIR

# --- Démarrage des conteneurs ---
echo "[start_integration] Pull de l'image et démarrage des conteneurs..."
cd /home/ec2-user/azurcarpark

docker-compose \
  -f docker-compose.yml \
  -f docker-compose.integration.yml \
  pull

docker-compose \
  -f docker-compose.yml \
  -f docker-compose.integration.yml \
  up -d

echo "[start_integration] Environnement d'intégration démarré."

