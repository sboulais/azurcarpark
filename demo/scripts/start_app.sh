#!/bin/bash
# =============================================================
# start_app.sh — Dispatcher de démarrage
#
# Lit le tag EC2 "ENV" via IMDSv2 et appelle le script
# de démarrage correspondant à l'environnement.
#
# Prérequis EC2 :
#   - Option "Allow instance metadata tags" activée sur l'instance
#     (aws ec2 modify-instance-metadata-options --instance-metadata-tags enabled)
#   - Rôle IAM EC2 avec ec2:DescribeInstances ou accès aux tags via metadata
# =============================================================
set -euo pipefail

echo "[start_app] Détection de l'environnement via les métadonnées EC2 (IMDSv2)..."

# Obtenir le token IMDSv2 (requis depuis 2021 sur les nouvelles instances)
TOKEN=$(curl -s -X PUT "http://169.254.169.254/latest/api/token" \
  -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")

# Lire le tag "ENV" directement depuis les métadonnées (nécessite l'option activée)
ENVIRONMENT=$(curl -s \
  -H "X-aws-ec2-metadata-token: ${TOKEN}" \
  "http://169.254.169.254/latest/meta-data/tags/instance/ENV" 2>/dev/null || echo "")

# Fallback : lire via l'API EC2 si les tags metadata ne sont pas activés
if [ -z "${ENVIRONMENT}" ] || [ "${ENVIRONMENT}" = "404 - Not Found" ]; then
  echo "[start_app] Tags metadata non disponibles, lecture via l'API EC2..."
  REGION=$(curl -s \
    -H "X-aws-ec2-metadata-token: ${TOKEN}" \
    "http://169.254.169.254/latest/meta-data/placement/region")
  INSTANCE_ID=$(curl -s \
    -H "X-aws-ec2-metadata-token: ${TOKEN}" \
    "http://169.254.169.254/latest/meta-data/instance-id")
  ENVIRONMENT=$(aws ec2 describe-tags \
    --region "${REGION}" \
    --filters "Name=resource-id,Values=${INSTANCE_ID}" "Name=key,Values=ENV" \
    --query "Tags[0].Value" \
    --output text)
fi

echo "[start_app] Environnement détecté : ${ENVIRONMENT}"

SCRIPTS_DIR="$(dirname "$(realpath "$0")")"

case "${ENVIRONMENT}" in
  integration)
    bash "${SCRIPTS_DIR}/start_integration.sh"
    ;;
  prod)
    bash "${SCRIPTS_DIR}/start_prod.sh"
    ;;
  *)
    echo "[start_app] ERREUR : tag Env inconnu ou absent : '${ENVIRONMENT}'"
    echo "[start_app] Vérifiez que le tag 'Env' est défini sur l'instance EC2."
    exit 1
    ;;
esac

