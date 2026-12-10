#!/usr/bin/env bash
# Comprueba /actuator/health cada 5 minutos (cron). Tras 2 fallos seguidos reinicia el servicio si AUTO_RESTART=true.
source "$(dirname "$0")/common.sh"

ESTADO_FILE="${TMPDIR:-/tmp}/proyecto_2_healthcheck.fallos"
AUTO_RESTART="${AUTO_RESTART:-false}"

if curl -fsS -m 8 "$APP_URL/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; then
  [ -f "$ESTADO_FILE" ] && log INFO "La aplicación se recuperó"
  rm -f "$ESTADO_FILE"
  exit 0
fi

FALLOS=$(( $(cat "$ESTADO_FILE" 2>/dev/null || echo 0) + 1 ))
echo "$FALLOS" > "$ESTADO_FILE"
log ERROR "Health check fallido ($FALLOS seguido(s)) en $APP_URL"

if [ "$FALLOS" -ge 2 ] && [ "$AUTO_RESTART" = "true" ]; then
  log WARN "Reiniciando el servicio $SERVICE_NAME"
  systemctl restart "$SERVICE_NAME" && rm -f "$ESTADO_FILE"
fi
exit 1
