# Guía para el informe final: qué escribir y qué evidencias adjuntar

Esta guía ordena el informe según la rúbrica. Cada sección indica **qué contar**, **en qué archivo del proyecto está el detalle**
y **qué capturas o comandos adjuntar**. Los documentos de `docs/` están escritos para poder copiarlos casi completos al informe.

## Auditoría de la rúbrica (estado del aplicativo)

| Criterio | Estado antes | Qué se agregó | Qué falta hacer al equipo |
|---|---|---|---|
| 1. Pruebas y seguridad | 19 pruebas unitarias (todas en verde) | Pruebas de seguridad (autorización, CSRF, cabeceras, bloqueo de login), de integración con MySQL, de métricas y de reportes; cobertura JaCoCo; análisis de dependencias; 9 hallazgos corregidos | Ejecutar `mvn test`, completar la columna «Resultado obtenido» de los casos manuales, correr Dependency-Check, adjuntar capturas |
| 2. Despliegue | Solo `spring-boot:run` | JAR ejecutable con nombre fijo, perfiles `dev`/`prod`, Dockerfile, `docker-compose.yml`, servicio systemd, Nginx con HTTPS, `deploy.sh` con rollback, `smoke_test.sh` | Desplegar de verdad (Docker o Linux) y capturar la verificación |
| 3. Monitoreo | Un log de texto | Logs JSON con `requestId`, auditoría y errores en archivos separados; Actuator; 12 métricas propias y de JVM; Prometheus + Grafana con tablero; 7 alertas; plan documentado | Levantar el perfil `monitoring`, generar tráfico y capturar el tablero y las alertas |
| 4. Mantenimiento | Nada | 5 cron jobs (respaldo, verificación, salud, reporte de stock, limpieza), restauración, scripts probados con simulación, equivalentes para Windows, procedimientos documentados | Instalar el crontab (Linux/WSL/VM), ejecutar el procedimiento de recuperación real y capturarlo |
| 5. Producto final | Cubre todo el alcance del Avance 02 | Coherencia código/documentación; buenas prácticas (MVC, DAO, SOLID, TDD, librerías) | **Subir todo a GitHub con commits de cada integrante** y dominar el código (sobre todo `VentaService`, `SecurityConfig`, `LoginAttemptService`) |

## Capítulo A: Pruebas de software (criterio 1, taller de Testing)
- **Contar:** estrategia por niveles, herramientas y por qué (Mockito para aislar la lógica, MockMvc para seguridad, Testcontainers para probar con MySQL real), TDD aplicado a `VentaService`.
- **Detalle:** `docs/pruebas.md` (tablas de clases de prueba y casos funcionales F-01 a F-10).
- **Evidencias:** (1) consola con `mvn test` y el resumen `Tests run … Failures: 0`; (2) reporte `target/site/jacoco/index.html`; (3) un caso fallando y luego corregido, si lo tienen (muestra TDD); (4) capturas de los casos F-01 a F-10.

## Capítulo B: Pruebas de seguridad (criterio 1, taller de Seguridad)
- **Contar:** alcance, metodología (OWASP Top 10), tabla de hallazgos con su corrección (H-01 a H-09), casos manuales, riesgos residuales.
- **Detalle:** `docs/pruebas-seguridad.md`.
- **Evidencias:** (1) captura del bloqueo tras 5 intentos y la línea del log de auditoría (M-04); (2) `curl -I` mostrando las cabeceras (M-07); (3) 403 de un VENDEDOR en `/usuarios` (M-05); (4) reporte `dependency-check-report.html`; (5) opcional: informe de OWASP ZAP (*Automated Scan* contra `http://localhost:8080`).
- **Observaciones levantadas:** si el docente señala algo, agréguenlo como H-10, H-11… con la fecha de corrección y el commit.

## Capítulo C: Despliegue (criterio 2)
- **Contar:** arquitectura de despliegue (Nginx → aplicación → MySQL), empaquetado con Maven, perfiles, variables de entorno para secretos, configuración de Tomcat, pruebas de humo y rollback.
- **Detalle:** `docs/despliegue.md`, `Dockerfile`, `docker-compose.yml`, `deploy/`.
- **Evidencias:** (1) `mvn clean package` exitoso y el archivo `target/proyecto_2.jar`; (2) `docker compose ps` con servicios *healthy* (o `systemctl status`); (3) salida de `smoke_test.sh` en OK; (4) la aplicación abierta en el navegador; (5) un despliegue fallido con su rollback automático, si lo prueban.
- Diagrama sugerido: usuario → Nginx (HTTPS) → Spring Boot → MySQL, con Prometheus leyendo las métricas.

## Capítulo D: Monitoreo (criterio 3)
- **Contar:** qué se monitorea y por qué (tabla de métricas clave alineadas al negocio), niveles de log, herramientas, umbrales y respuesta a alertas.
- **Detalle:** `docs/plan-monitoreo.md` completo (es el «plan documentado de monitoreo» que pide la rúbrica).
- **Evidencias:** las 5 listadas al final de ese documento (tablero, health, métricas, logs JSON, alerta disparada).

## Capítulo E: Mantenimiento (criterio 4)
- **Contar:** tipos de mantenimiento, cron jobs con su horario y propósito, política de respaldos (RPO 24 h / RTO 30 min), procedimiento de recuperación.
- **Detalle:** `docs/mantenimiento.md`, `scripts/`, `deploy/crontab.example`.
- **Evidencias:** (1) `crontab -l`; (2) `mantenimiento.log` con respaldos y verificaciones; (3) listado de `/var/backups/proyecto_2` con los `.sql.gz`; (4) el CSV de stock bajo; (5) la prueba de recuperación de la sección 5 de ese documento paso a paso.

## Capítulo F: Producto final y control de versiones (criterio 5)
- **Contar:** cobertura del alcance (tabla RF-01 a RF-11 contra módulos, en el `README.md`), coherencia (cada requisito tiene su pantalla, código y prueba), buenas prácticas y autoría (quién hizo qué).
- **GitHub (evidencia clave):**
  ```bash
  git init && git add . && git commit -m "feat: proyecto base"
  git branch -M main && git remote add origin https://github.com/USUARIO/REPO.git && git push -u origin main
  ```
  Reglas: ramas por funcionalidad (`feature/monitoreo`), **commits pequeños de cada integrante** con su propio usuario, *pull requests* revisados por otro compañero y `docs/` versionado. Capturar el historial de commits, las ramas y los PR.
- **Autoría:** repartan la explicación del código (quién defiende `VentaService`, la seguridad, el despliegue, el monitoreo). Todo lo agregado está comentado para poder explicarlo.

## Orden sugerido de trabajo (checklist)
1. [ ] Importar el proyecto, `mvn test` en verde y subir a GitHub.
2. [ ] Cargar `scripts/sql/datos_demo.sql` y recorrer los casos F-01 a F-10 con capturas.
3. [ ] Casos de seguridad M-01 a M-11 y `mvn -Pseguridad verify`.
4. [ ] `docker compose --profile monitoring up -d --build`; generar ventas; capturar Grafana y alertas.
5. [ ] Instalar cron (WSL/VM/Linux), correr respaldo, verificación y la prueba de recuperación.
6. [ ] Armar el informe con esta guía y los documentos de `docs/`.
