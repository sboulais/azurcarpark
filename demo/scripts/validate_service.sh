#!/bin/bash
# =============================================================
# validate_service.sh — Vérification post-déploiement
#
# Interroge /actuator/health (endpoint public, sans authentification)
# jusqu'à obtenir HTTP 200, ou échoue après MAX_RETRIES tentatives.
# CodeDeploy annule et rollback le déploiement si ce script exit != 0.
# =============================================================
set -euo pipefail

HEALTH_URL="http://localhost:8080/actuator/health"
MAX_RETRIES=24
RETRY_DELAY=10

echo "[validate_service] Vérification de l'état de l'application..."
echo "[validate_service] URL    : ${HEALTH_URL}"
echo "[validate_service] Délai  : ${MAX_RETRIES} tentatives × ${RETRY_DELAY}s = max $((MAX_RETRIES * RETRY_DELAY))s"
echo "[validate_service] (MySQL healthcheck peut prendre jusqu'à 150s avant que l'app démarre)"

for i in $(seq 1 "${MAX_RETRIES}"); do
  HTTP_STATUS=$(curl --silent --output /dev/null \
    --write-out "%{http_code}" \
    --max-time 5 \
    "${HEALTH_URL}" 2>/dev/null || true)

  if [ "${HTTP_STATUS}" = "200" ]; then
    echo "[validate_service] ✓ Application opérationnelle (tentative ${i}/${MAX_RETRIES}, HTTP ${HTTP_STATUS})."
    exit 0
  fi

  echo "[validate_service] Tentative ${i}/${MAX_RETRIES} — HTTP ${HTTP_STATUS}. Attente ${RETRY_DELAY}s..."
  sleep "${RETRY_DELAY}"
done

echo "[validate_service] ✗ ÉCHEC : l'application n'a pas répondu après $((MAX_RETRIES * RETRY_DELAY))s."
echo "[validate_service] Vérifiez les logs Docker : docker logs azurcarpark-app"
exit 1

