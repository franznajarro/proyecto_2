#!/usr/bin/env bash
# Respaldo completo de la base de datos: dump comprimido + checksum + verificación + rotación.
# Uso: ./backup_db.sh        (programado en cron todos los días a las 02:00)
source "$(dirname "$0")/common.sh"

mkdir -p "$BACKUP_DIR"
SELLO="$(date +%Y%m%d_%H%M%S)"
DESTINO="$BACKUP_DIR/${DB_NAME}_${SELLO}.sql.gz"
TEMPORAL="$DESTINO.partial"

limpiar() { rm -f "$TEMPORAL"; }
fallo()   { log ERROR "El respaldo falló (código $?). No se conservó ningún archivo parcial."; limpiar; exit 1; }
trap fallo ERR

log INFO "Iniciando respaldo de '$DB_NAME'"
dump_cmd --single-transaction --routines --triggers --no-tablespaces "$DB_NAME" | gzip -9 > "$TEMPORAL"

# Verificación: archivo íntegro, no vacío y con las tablas esperadas
gzip -t "$TEMPORAL"
TABLAS="$(zcat "$TEMPORAL" | grep -c 'CREATE TABLE' || true)"
if [ "$TABLAS" -lt 7 ]; then
  log ERROR "El respaldo contiene $TABLAS tablas (se esperaban al menos 7)."
  limpiar; exit 1
fi

mv "$TEMPORAL" "$DESTINO"
( cd "$BACKUP_DIR" && sha256sum "$(basename "$DESTINO")" > "$(basename "$DESTINO").sha256" )
TAMANO="$(du -h "$DESTINO" | cut -f1)"
log INFO "Respaldo creado: $DESTINO ($TAMANO, $TABLAS tablas)"

# Rotación: elimina respaldos más antiguos que RETENTION_DAYS
BORRADOS="$(find "$BACKUP_DIR" -name "${DB_NAME}_*.sql.gz*" -mtime +"$RETENTION_DAYS" -print -delete | wc -l)"
log INFO "Rotación: $BORRADOS archivo(s) con más de $RETENTION_DAYS días eliminados"
