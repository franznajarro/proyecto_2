#!/usr/bin/env bash
# Funciones y variables comunes de los scripts de mantenimiento. Se usa con: source "$(dirname "$0")/common.sh"
set -euo pipefail

# Archivo de configuración: /etc/proyecto_2/proyecto_2.env (servidor) o .env en la carpeta del proyecto
RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ENV_FILE:-/etc/proyecto_2/proyecto_2.env}"
[ -f "$ENV_FILE" ] || ENV_FILE="$RAIZ/.env"
if [ -f "$ENV_FILE" ]; then
  set -a; # shellcheck disable=SC1090
  . "$ENV_FILE"; set +a
fi

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-proyecto_2_db}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-}"
DB_CONTAINER="${DB_CONTAINER:-}"           # si la BD corre en Docker, nombre del contenedor
BACKUP_DIR="${BACKUP_DIR:-/var/backups/proyecto_2}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
REPORT_DIR="${REPORT_DIR:-/var/reports/proyecto_2}"
APP_URL="${APP_URL:-http://localhost:8080}"
SERVICE_NAME="${SERVICE_NAME:-proyecto_2}"
APP_LOG_DIR="${APP_LOG_DIR:-/opt/proyecto_2/logs}"

LOG_DIR="${MANT_LOG_DIR:-/var/log/proyecto_2}"
mkdir -p "$LOG_DIR" 2>/dev/null || LOG_DIR="$RAIZ/logs"
mkdir -p "$LOG_DIR"
LOG_FILE="$LOG_DIR/mantenimiento.log"

log() { # log NIVEL mensaje
  local nivel="$1"; shift
  echo "$(date '+%Y-%m-%d %H:%M:%S') $nivel [$(basename "$0")] $*" | tee -a "$LOG_FILE" >&2
}

# Ejecuta mysql / mysqldump en el host o dentro del contenedor (sin pasar la clave por la línea de comandos)
mysql_cmd() {
  if [ -n "$DB_CONTAINER" ]; then
    docker exec -i -e MYSQL_PWD="$DB_PASSWORD" "$DB_CONTAINER" mysql -u"$DB_USER" "$@"
  else
    MYSQL_PWD="$DB_PASSWORD" mysql -h"$DB_HOST" -P"$DB_PORT" -u"$DB_USER" "$@"
  fi
}
dump_cmd() {
  if [ -n "$DB_CONTAINER" ]; then
    docker exec -e MYSQL_PWD="$DB_PASSWORD" "$DB_CONTAINER" mysqldump -u"$DB_USER" "$@"
  else
    MYSQL_PWD="$DB_PASSWORD" mysqldump -h"$DB_HOST" -P"$DB_PORT" -u"$DB_USER" "$@"
  fi
}
