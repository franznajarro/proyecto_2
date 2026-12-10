#!/usr/bin/env bash
# Prueba real de recuperación: restaura el último respaldo en una base temporal y cuenta sus tablas.
# Un respaldo que nunca se restauró no es un respaldo. Programado semanalmente en cron.
source "$(dirname "$0")/common.sh"

ULTIMO="$(ls -1t "$BACKUP_DIR"/${DB_NAME}_*.sql.gz 2>/dev/null | head -1 || true)"
[ -n "$ULTIMO" ] || { log ERROR "No hay respaldos en $BACKUP_DIR"; exit 1; }

TEMP_DB="${DB_NAME}_verificacion"
log INFO "Verificando $ULTIMO en la base temporal $TEMP_DB"
mysql_cmd -e "DROP DATABASE IF EXISTS \`$TEMP_DB\`"
"$(dirname "$0")/restore_db.sh" "$ULTIMO" --yes --target-db "$TEMP_DB" >/dev/null

TABLAS="$(mysql_cmd -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$TEMP_DB'")"
mysql_cmd -e "DROP DATABASE IF EXISTS \`$TEMP_DB\`"
if [ "$TABLAS" -ge 7 ]; then
  log INFO "Verificación CORRECTA: $TABLAS tablas restauradas"
else
  log ERROR "Verificación FALLIDA: solo $TABLAS tablas restauradas"; exit 1
fi
