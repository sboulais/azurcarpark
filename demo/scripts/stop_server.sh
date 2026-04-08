#!/bin/bash
# =============================================================
# stop_server.sh — Arrêt des conteneurs azurcarpark
#
# Utilise docker stop/rm directement pour ne pas dépendre
# des variables d'environnement requises par docker-compose.
# Appelé par CodeDeploy AVANT la copie des nouveaux fichiers.
# =============================================================
set -euo pipefail

echo "[stop_server] Arrêt des conteneurs azurcarpark..."

# Arrêt gracieux du conteneur applicatif (30s max)
if docker ps -q --filter "name=azurcarpark-app" | grep -q .; then
  echo "[stop_server] Arrêt de azurcarpark-app..."
  docker stop --time 30 azurcarpark-app || true
  docker rm azurcarpark-app || true
else
  echo "[stop_server] azurcarpark-app n'est pas en cours d'exécution."
fi

# Suppression du conteneur Flyway (déjà arrêté après les migrations, mais encore présent)
if docker ps -aq --filter "name=azurcarpark-flyway" | grep -q .; then
  echo "[stop_server] Suppression du conteneur azurcarpark-flyway (arrêté)..."
  docker rm azurcarpark-flyway || true
fi

# Arrêt du conteneur MySQL (après l'app pour éviter les erreurs de connexion)
if docker ps -q --filter "name=azurcarpark-db" | grep -q .; then
  echo "[stop_server] Arrêt de azurcarpark-db..."
  docker stop --time 30 azurcarpark-db || true
  docker rm azurcarpark-db || true
else
  echo "[stop_server] azurcarpark-db n'est pas en cours d'exécution."
fi

# Supprimer le réseau Docker si présent (sera recréé au démarrage)
docker network rm azurcarpark-net 2>/dev/null || true

echo "[stop_server] Arrêt terminé. Les données MySQL (/data/mysql) sont intactes."

