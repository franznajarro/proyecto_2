#!/usr/bin/env bash
# Reporte diario (cron 07:00) de productos activos con stock menor o igual al mínimo, en CSV.
source "$(dirname "$0")/common.sh"

mkdir -p "$REPORT_DIR"
SALIDA="$REPORT_DIR/stock_bajo_$(date +%Y%m%d).csv"
CONSULTA="SELECT p.codigo AS codigo, p.nombre AS producto, c.nombre AS categoria, p.stock AS stock, p.stock_minimo AS minimo
          FROM producto p JOIN categoria c ON c.id_categoria = p.id_categoria
          WHERE p.estado = TRUE AND p.stock <= p.stock_minimo ORDER BY p.stock, p.nombre"

mysql_cmd -B "$DB_NAME" -e "$CONSULTA" \
  | awk -F'\t' '{ for (i = 1; i <= NF; i++) { gsub(/"/, "\"\"", $i); printf "%s\"%s\"", (i > 1 ? "," : ""), $i } print "" }' \
  > "$SALIDA"

FILAS=$(( $(wc -l < "$SALIDA") - 1 ))
if [ "$FILAS" -gt 0 ]; then
  log WARN "$FILAS producto(s) con stock bajo. Reporte: $SALIDA"
else
  log INFO "Sin productos con stock bajo. Reporte: $SALIDA"
fi
find "$REPORT_DIR" -name 'stock_bajo_*.csv' -mtime +90 -delete
