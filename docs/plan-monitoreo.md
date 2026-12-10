# Plan de monitoreo

## 1. Objetivo
Detectar a tiempo caídas, lentitud, errores, intentos de intrusión y problemas de inventario, con datos objetivos para decidir
qué corregir. Cubre tres frentes: **logs** (qué pasó), **métricas** (cómo va) y **salud** (¿está vivo?).

## 2. Herramientas

| Herramienta | Función | Dónde |
|---|---|---|
| Logback + logstash-logback-encoder | Logs estructurados en JSON con niveles | `logback-spring.xml` |
| Spring Boot Actuator | Estado de salud (`/actuator/health`), información de versión, métricas | `application.properties` |
| Micrometer + Prometheus | Recolección de métricas técnicas y de negocio cada 15 s | `monitoring/prometheus.yml` |
| Grafana | Tablero visual «Proyecto 2 - Salud y negocio» (12 paneles) | `monitoring/grafana/` |
| Reglas de alerta de Prometheus | Avisos por umbral (se ven en `:9090/alerts`) | `monitoring/alerts.yml` |
| `scripts/healthcheck.sh` (cron) | Comprobación cada 5 min y reinicio automático tras 2 fallos | `deploy/crontab.example` |

Puesta en marcha: `docker compose --profile monitoring up -d --build` (ver `docs/despliegue.md`).

## 3. Logs estructurados

| Archivo (`logs/`) | Contenido | Formato | Retención |
|---|---|---|---|
| `app.json.log` | Todos los eventos INFO o superiores | JSON, una línea por evento | 30 días, 500 MB máx. |
| `error.log` | Solo ERROR con la traza completa | Texto | 60 días |
| `auditoria.json.log` | Inicios de sesión, ventas, altas y cambios de usuarios | JSON | 180 días |

Cada evento incluye `@timestamp`, `level`, `logger_name`, `message`, `app` y, en peticiones web, `requestId` (identificador único
que también viaja en la cabecera `X-Request-Id`) y `usuario`. Con el `requestId` se sigue una operación de punta a punta.

**Niveles:** `ERROR` fallo que requiere acción (excepción no controlada, respuesta 5xx) · `WARN` situación anómala pero controlada
(stock insuficiente, login fallido, petición de más de 1 s) · `INFO` eventos normales de negocio (venta registrada, usuario creado,
exportación) · `DEBUG` detalle técnico, solo con el perfil `dev`.
**Qué no se registra:** contraseñas, tokens, cuerpo de las peticiones ni cadenas de consulta. Los datos del usuario se sanean (`Logs.limpio`).

Consultas útiles:
```bash
jq 'select(.level=="ERROR")' logs/app.json.log                       # errores
jq 'select(.message|test("Login fallido"))' logs/auditoria.json.log  # intentos fallidos
jq 'select(.requestId=="a1b2c3d4")' logs/app.json.log                # seguir una operación
```

## 4. Métricas clave (alineadas al sistema)

| Métrica (Prometheus) | Qué mide | Por qué importa al negocio | Umbral / alerta |
|---|---|---|---|
| `up{job="proyecto_2"}` | Aplicación accesible | Sin ella no se vende | 0 durante 1 min → **crítica** |
| `hikaricp_connections_pending`, `hikaricp_connections_timeout_total` | Conexiones a la BD | Sin BD no se registran ventas | pendientes > 0 por 2 min → **crítica** |
| `http_server_requests_seconds_count{status=~"5.."}` | Errores del servidor | Fallos visibles al usuario | > 0,05/s por 5 min → alta |
| `http_server_requests_seconds_bucket` (p95) | Latencia | Venta ágil es parte de la propuesta de valor | > 1 s por 10 min → media |
| `proyecto2_ventas_registradas_total` | Ventas confirmadas | Actividad comercial; una caída brusca indica un problema | Informativa (panel) |
| `proyecto2_ventas_monto` | Monto de cada venta (soles) | Ingresos del día | Informativa (panel) |
| `proyecto2_ventas_duracion_seconds` | Tiempo de registrar una venta | Experiencia del vendedor en caja | p95 en panel; investigar si > 1 s |
| `proyecto2_ventas_stock_insuficiente_total` | Ventas rechazadas por falta de stock | Demanda insatisfecha | Informativa |
| `proyecto2_inventario_bajo_stock` | Productos bajo su mínimo | Evita quiebres de stock (estrategia de la empresa) | > 5 durante 30 min → baja |
| `proyecto2_login_fallidos_total` | Credenciales incorrectas | Detección de fuerza bruta | > 10 en 5 min → alta |
| `jvm_memory_used_bytes` / `jvm_memory_max_bytes` | Memoria heap | Prevención de caídas por memoria | > 85 % por 10 min → media |
| `proyecto2_reportes_excel_total` | Reportes exportados | Uso de la función de reportes | Informativa |

## 5. Salud del sistema
`GET /actuator/health` responde `{"status":"UP"}` solo cuando la aplicación y la conexión a MySQL (y el espacio en disco) están bien.
Es público a propósito (sin detalles) para poder usarlo en balanceadores, Docker (`HEALTHCHECK`) y `healthcheck.sh`.
`/actuator/info` muestra versión y fecha de compilación. `/actuator/prometheus` y `/actuator/metrics` solo para administradores o la red local.

## 6. Respuesta a alertas

| Alerta | Primer paso | Si persiste |
|---|---|---|
| AplicacionCaida | `systemctl status proyecto_2` o `docker logs proyecto2-app`; revisar `error.log` | Reiniciar el servicio; si falló tras un despliegue, hacer rollback |
| BaseDeDatosSinConexiones | Comprobar que MySQL esté activo y aceptando conexiones | Reiniciar MySQL; restaurar respaldo si hay corrupción |
| ErroresDelServidor | Buscar `level=ERROR` en `app.json.log` y seguir el `requestId` | Corregir el defecto y volver a desplegar |
| RespuestaLenta | Revisar CPU/heap en Grafana y consultas lentas en MySQL | Aumentar memoria, agregar índices |
| PosibleAtaqueDeFuerzaBruta | Revisar el origen en `auditoria.json.log` | Bloquear la IP en Nginx / firewall |
| ProductosConStockBajo | Abrir el reporte diario `stock_bajo_AAAAMMDD.csv` | Avisar al encargado para reponer |
| MemoriaJVMAlta | Ver tendencia del heap | Subir `-Xmx` o revisar fugas |

## 7. Responsables y revisión
- **Operación diaria:** revisar el tablero de Grafana al inicio de la jornada (2 min) y el reporte de stock bajo.
- **Semanal:** revisar errores y logins fallidos de la semana; confirmar que corrió `verify_backup.sh`.
- **Mensual:** revisar si los umbrales siguen siendo adecuados con los datos reales.
- Responsables sugeridos: Jefe de Proyecto (revisión semanal), QA/BD (respaldos y alertas de BD), Backend (errores y rendimiento).

## 8. Evidencias a adjuntar
1. Captura del tablero de Grafana con datos (generar tráfico con ventas de prueba).
2. Captura de `http://localhost:8080/actuator/health` y de `/actuator/prometheus` (líneas `proyecto2_*`).
3. Captura de `:9090/targets` con el estado UP y de `:9090/alerts`.
4. Fragmento de `app.json.log` y de `auditoria.json.log`.
5. Prueba de una alerta: detener la aplicación 1 min y capturar `AplicacionCaida` en estado *firing*.
