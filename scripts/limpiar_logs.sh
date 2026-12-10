#!/usr/bin/env bash
# Mantenimiento semanal (cron domingo 03:30): comprime logs viejos y elimina los que superan la retención.
# Logback ya rota y comprime por tamaño/fecha; este script cubre los restos y los logs de mantenimiento.
source "$(dirname "$0")/common.sh"

DIAS_COMPRIMIR=7; DIAS_BORRAR=60
for dir in "$APP_LOG_DIR" "$LOG_DIR"; do
  [ -d "$dir" ] || continue
  find "$dir" -type f -name '*.log' ! -name 'app.json.log' ! -name 'auditoria.json.log' ! -name 'error.log' \
       ! -name 'mantenimiento.log' -mtime +"$DIAS_COMPRIMIR" -exec gzip -f {} \;
  BORRADOS="$(find "$dir" -type f -name '*.gz' -mtime +"$DIAS_BORRAR" -print -delete | wc -l)"
  log INFO "Limpieza de $dir: $BORRADOS archivo(s) con más de $DIAS_BORRAR días eliminados"
done
USO="$(df -P "$BACKUP_DIR" 2>/dev/null | awk 'NR==2 {print $5}' || true)"
[ -n "$USO" ] && log INFO "Uso de disco en la partición de respaldos: $USO"
