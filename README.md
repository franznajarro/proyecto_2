# Proyecto 2 — Sistema web de gestión de productos, inventario y ventas

Curso Integrador 1 · Spring Boot 3 · Thymeleaf · JDBC/DAO · MySQL 8 · Java 17+

## Módulos (alcance)
| Módulo | Rol | Requerimientos |
|---|---|---|
| Login / logout, roles | todos | RF-01, RF-03 |
| Usuarios y roles | ADMIN | RF-02 |
| Categorías | ADMIN | RF-05 |
| Productos (CRUD + desactivar) | ADMIN edita, VENDEDOR consulta | RF-04 |
| Inventario con alertas de stock | ambos | RF-06 |
| Clientes | ambos | RF-07 |
| Registro de ventas (transaccional) | ambos | RF-08 |
| Descuento automático de stock | automático | RF-09 |
| Reportes de ventas e inventario | ADMIN | RF-10 |
| Exportación a Excel (Apache POI) | ADMIN | RF-11 |

## Ejecución rápida (desarrollo)
```bash
export DB_USER=root DB_PASSWORD=tu_clave      # Windows PowerShell: $env:DB_PASSWORD="tu_clave"
mvn spring-boot:run
```
Abrir http://localhost:8080 → `admin@sportzone.pe` / `Admin123!` (clave de desarrollo; se cambia con `ADMIN_PASSWORD`).
La base `proyecto_2_db`, las tablas y los datos iniciales se crean solos. Datos de demostración: `scripts/sql/datos_demo.sql`.

## Despliegue con Docker (aplicación + MySQL + monitoreo)
```bash
cp .env.example .env            # editar claves
docker compose --profile monitoring up -d --build
```
Aplicación `:8080` · Grafana `:3000` · Prometheus `:9090`. Detalle y alternativa con systemd/Nginx: `docs/despliegue.md`.

## Pruebas
```bash
mvn test            # unitarias + seguridad (+ integración con MySQL si hay Docker)
```
Cobertura: `target/site/jacoco/index.html`. Análisis de dependencias: `mvn -Pseguridad verify`. Detalle: `docs/pruebas.md`.

## Arquitectura
`controller` → `service` → `dao` (interfaz + JDBC) → MySQL · `model` · `security` · `config` · `util`.
MVC, DAO, SOLID (S y D) y TDD. Librerías de apoyo: Apache POI, Guava, Commons Lang3, Logback.

## Seguridad
BCrypt · autorización por rol · CSRF · bloqueo temporal tras 5 intentos fallidos · cabeceras CSP/X-Frame/Referrer ·
cookies HttpOnly/SameSite · SQL parametrizado · validación en servidor · secretos por variables de entorno ·
logs sin datos sensibles. Reporte: `docs/pruebas-seguridad.md`.

## Monitoreo y mantenimiento
- Logs JSON (`logs/app.json.log`, `logs/auditoria.json.log`, `logs/error.log`) con `requestId` por petición.
- `/actuator/health`, `/actuator/info`, `/actuator/prometheus` (métricas `proyecto2_*` de negocio y seguridad).
- Cron: respaldo diario, verificación semanal, health check, reporte de stock bajo, limpieza de logs (`deploy/crontab.example`).
- Documentos: `docs/plan-monitoreo.md`, `docs/mantenimiento.md`.

## Estructura
```
src/main/java/pe/proyecto_2/   código    |  src/test/java/   pruebas
src/main/resources/            plantillas, estáticos, SQL, perfiles, logback
scripts/                       respaldo, restauración, cron, despliegue, pruebas de humo, SQL de demo
deploy/  monitoring/           systemd, Nginx, crontab · Prometheus, alertas, Grafana
docs/                          pruebas, seguridad, despliegue, monitoreo, mantenimiento, guía del informe
```

## Equipo
Javier (Jefe de proyecto) · Franz (Backend) · Ricardo (Frontend/UX) · Miguel (QA/BD)
