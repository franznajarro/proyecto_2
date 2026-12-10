#!/usr/bin/env bash
# Restaura un respaldo. Uso: ./restore_db.sh archivo.sql.gz [--yes] [--target-db NOMBRE]
# Por seguridad pide confirmación porque SOBRESCRIBE los datos de la base destino.
source "$(dirname "$0")/common.sh"

ARCHIVO="${1:-}"; shift || true
CONFIRMA="no"; DESTINO_DB="$DB_NAME"
while [ $# -gt 0 ]; do
  case "$1" in
    --yes) CONFIRMA="si" ;;
    --target-db) DESTINO_DB="${2:?falta el nombre de la base}"; shift ;;
    *) echo "Opción desconocida: $1" >&2; exit 2 ;;
  esac
  shift
done

[ -n "$ARCHIVO" ] && [ -f "$ARCHIVO" ] || { echo "Uso: $0 archivo.sql.gz [--yes] [--target-db NOMBRE]" >&2; exit 2; }

if [ -f "$ARCHIVO.sha256" ]; then
  ( cd "$(dirname "$ARCHIVO")" && sha256sum -c "$(basename "$ARCHIVO").sha256" ) >/dev/null \
    || { log ERROR "El checksum no coincide: el respaldo está dañado."; exit 1; }
  log INFO "Checksum verificado"
fi
gzip -t "$ARCHIVO"

if [ "$CONFIRMA" != "si" ]; then
  read -r -p "Se restaurará '$ARCHIVO' sobre la base '$DESTINO_DB'. ¿Continuar? (escriba SI): " R
  [ "$R" = "SI" ] || { echo "Cancelado."; exit 1; }
fi

mysql_cmd -e "CREATE DATABASE IF NOT EXISTS \`$DESTINO_DB\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
gunzip -c "$ARCHIVO" | mysql_cmd "$DESTINO_DB"
log INFO "Restauración completada en '$DESTINO_DB' desde $ARCHIVO"
