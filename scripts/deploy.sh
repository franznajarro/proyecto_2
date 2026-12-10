#!/usr/bin/env bash
# Despliegue en un servidor Linux con systemd. Compila, prueba, publica el JAR, reinicia y verifica.
# Si la verificación falla, vuelve automáticamente a la versión anterior (rollback).
# Uso: ./deploy.sh [--skip-tests]
set -euo pipefail
cd "$(dirname "$0")/.."

APP_DIR="${APP_DIR:-/opt/proyecto_2}"
SERVICE="${SERVICE_NAME:-proyecto_2}"
APP_URL="${APP_URL:-http://localhost:8080}"
SUDO="${SUDO:-sudo}"
MVN_ARGS="-B -q clean package"
[ "${1:-}" = "--skip-tests" ] && MVN_ARGS="$MVN_ARGS -DskipTests"

echo "[1/5] Compilando y ejecutando pruebas (mvn $MVN_ARGS)"
mvn $MVN_ARGS
JAR="target/proyecto_2.jar"
[ -f "$JAR" ] || { echo "No se generó $JAR"; exit 1; }

echo "[2/5] Guardando la versión actual para rollback"
if [ -f "$APP_DIR/proyecto_2.jar" ]; then $SUDO cp "$APP_DIR/proyecto_2.jar" "$APP_DIR/proyecto_2.jar.previo"; fi

echo "[3/5] Publicando el nuevo JAR en $APP_DIR"
$SUDO install -m 0640 "$JAR" "$APP_DIR/proyecto_2.jar"

echo "[4/5] Reiniciando el servicio $SERVICE"
$SUDO systemctl restart "$SERVICE"

echo "[5/5] Esperando a que la aplicación esté UP (máx. 90 s)"
for i in $(seq 1 30); do
  if curl -fsS -m 5 "$APP_URL/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; then
    echo "Aplicación UP tras $((i*3)) s"
    ./scripts/smoke_test.sh "$APP_URL" && { echo "DESPLIEGUE EXITOSO"; exit 0; }
    break
  fi
  sleep 3
done

echo "El despliegue falló. Ejecutando rollback..."
if [ -f "$APP_DIR/proyecto_2.jar.previo" ]; then
  $SUDO cp "$APP_DIR/proyecto_2.jar.previo" "$APP_DIR/proyecto_2.jar"
  $SUDO systemctl restart "$SERVICE"
  echo "Se restauró la versión anterior."
else
  echo "No hay versión anterior para restaurar."
fi
exit 1
