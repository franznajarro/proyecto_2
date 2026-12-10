#!/usr/bin/env bash
# Pruebas de humo tras un despliegue. Uso: ./smoke_test.sh [URL]   (por defecto http://localhost:8080)
URL="${1:-${APP_URL:-http://localhost:8080}}"
FALLOS=0

comprobar() { # comprobar "descripción" "código esperado" URL
  local codigo
  codigo="$(curl -s -o /dev/null -m 10 -w '%{http_code}' "$3" || echo 000)"
  if [ "$codigo" = "$2" ]; then echo "OK    $1 ($codigo)"; else echo "FALLO $1: se esperaba $2 y llegó $codigo"; FALLOS=$((FALLOS+1)); fi
}

comprobar "La pantalla de login responde"            200 "$URL/login"
comprobar "Una página protegida redirige al login"   302 "$URL/productos"
comprobar "El área de administración exige sesión"   302 "$URL/usuarios"
comprobar "El estado de salud responde"              200 "$URL/actuator/health"
if curl -s -m 10 "$URL/actuator/health" | grep -q '"status":"UP"'; then echo "OK    La aplicación y la base de datos están UP"
else echo "FALLO El estado de salud no es UP"; FALLOS=$((FALLOS+1)); fi
curl -sI -m 10 "$URL/login" | grep -qi '^content-security-policy' \
  && echo "OK    Cabecera Content-Security-Policy presente" \
  || { echo "FALLO Falta la cabecera Content-Security-Policy"; FALLOS=$((FALLOS+1)); }

echo "-----"; [ "$FALLOS" -eq 0 ] && echo "Todas las pruebas de humo pasaron" || echo "$FALLOS prueba(s) fallida(s)"
exit "$FALLOS"
