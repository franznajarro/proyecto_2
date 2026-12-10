# Guía de despliegue

La aplicación se empaqueta con Maven como un **JAR ejecutable** (Tomcat embebido). Hay tres formas de desplegarla; para la
demostración se recomienda la opción A.

| Opción | Cuándo usarla | Requisitos |
|---|---|---|
| A. Docker Compose | Demostración y servidores con Docker. Levanta aplicación + MySQL (+ Prometheus y Grafana) con un comando | Docker Desktop o Docker Engine |
| B. Servidor Linux con systemd | Entorno cercano a producción (Ubuntu/Debian) | JDK 21, MySQL 8, Nginx (opcional) |
| C. Ejecución local | Desarrollo | JDK 17+, Maven, MySQL |

## 1. Construcción con Maven

```bash
mvn clean package                 # compila, ejecuta las pruebas y genera target/proyecto_2.jar
java -jar target/proyecto_2.jar   # arranque directo (perfil por defecto)
```
Perfiles de Spring: `dev` (plantillas sin caché, logs DEBUG) y `prod` (claves obligatorias por variable de entorno,
cookie segura, cabeceras de proxy). Se activa con `--spring.profiles.active=prod` o `SPRING_PROFILES_ACTIVE=prod`.

## 2. Opción A: Docker Compose

```bash
cp .env.example .env              # editar las claves
docker compose up -d --build      # app + MySQL
docker compose --profile monitoring up -d --build   # además Prometheus (9090) y Grafana (3000)
docker compose ps                 # los servicios deben estar "healthy"
./scripts/smoke_test.sh           # pruebas de humo
```
- Aplicación: http://localhost:8080 — Grafana: http://localhost:3000 (usuario `admin`, clave `GRAFANA_PASSWORD`) — Prometheus: http://localhost:9090
- Los datos de MySQL persisten en el volumen `db_data`; los logs en `app_logs`.
- Actualizar a una nueva versión: `git pull && docker compose up -d --build`.
- Detener: `docker compose down` (agregar `-v` solo si se quiere borrar los datos).

## 3. Opción B: servidor Linux (systemd)

1. **Preparar el servidor** (Ubuntu 22.04/24.04):
   ```bash
   sudo apt update && sudo apt install -y openjdk-21-jre-headless mysql-server nginx
   sudo useradd --system --home /opt/proyecto_2 --shell /usr/sbin/nologin proyecto2
   sudo mkdir -p /opt/proyecto_2/logs /etc/proyecto_2 /var/backups/proyecto_2 /var/log/proyecto_2
   sudo chown -R proyecto2:proyecto2 /opt/proyecto_2 /var/backups/proyecto_2 /var/log/proyecto_2
   ```
2. **Base de datos** (usuario con permisos solo sobre su base):
   ```sql
   CREATE DATABASE proyecto_2_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'proyecto2'@'localhost' IDENTIFIED BY 'clave_segura';
   GRANT ALL PRIVILEGES ON proyecto_2_db.* TO 'proyecto2'@'localhost';
   ```
3. **Configuración**: copiar `deploy/proyecto_2.env.example` a `/etc/proyecto_2/proyecto_2.env`, completar las claves y
   proteger el archivo: `sudo chmod 600 /etc/proyecto_2/proyecto_2.env && sudo chown proyecto2: /etc/proyecto_2/proyecto_2.env`.
4. **Servicio**: `sudo cp deploy/proyecto_2.service /etc/systemd/system/ && sudo systemctl daemon-reload && sudo systemctl enable proyecto_2`.
5. **Publicar**: `./scripts/deploy.sh` (compila, prueba, copia el JAR, reinicia, espera el estado UP, corre las pruebas de humo y
   **vuelve a la versión anterior si algo falla**).
6. **Nginx y HTTPS** (opcional pero recomendado): copiar `deploy/nginx.conf` a `/etc/nginx/sites-available/`, ajustar el dominio,
   obtener el certificado con `sudo certbot --nginx` y poner `COOKIE_SECURE=true`.
7. **Tareas programadas**: instalar `deploy/crontab.example` (ver `docs/mantenimiento.md`).

Comandos útiles: `sudo systemctl status proyecto_2`, `journalctl -u proyecto_2 -f`, `tail -f /opt/proyecto_2/logs/app.json.log`.

## 4. Configuración del servidor de aplicaciones (Tomcat embebido)

| Parámetro | Valor | Dónde | Motivo |
|---|---|---|---|
| Puerto | 8080 | `server.port` | Nginx hace proxy desde 80/443 |
| Hilos máximos | 100 | `server.tomcat.threads.max` (prod) | Suficiente para una tienda pequeña |
| Pool de conexiones | 10 | `spring.datasource.hikari.maximum-pool-size` | Evita saturar MySQL |
| Memoria JVM | `-Xms256m -Xmx512m` | `proyecto_2.service` / `JAVA_OPTS` | Ajustar con la métrica de heap |
| Compresión | gzip para HTML/CSS/JS | `server.compression.*` | Menos ancho de banda |
| Cierre ordenado | 20 s | `server.shutdown=graceful` | No corta ventas en curso al reiniciar |
| Sesión | 30 min, HttpOnly, SameSite | `server.servlet.session.*` | Seguridad |

## 5. Verificación posterior al despliegue

```bash
./scripts/smoke_test.sh http://localhost:8080
```
Comprueba: login responde 200; las páginas protegidas redirigen al login; el estado de salud es UP (aplicación y base de datos);
la cabecera Content-Security-Policy está presente. **Evidencia:** captura de la salida con todas las líneas en OK.

## 6. Rollback

- `deploy.sh` lo hace solo si la verificación falla (restaura `proyecto_2.jar.previo`).
- Manual: `sudo cp /opt/proyecto_2/proyecto_2.jar.previo /opt/proyecto_2/proyecto_2.jar && sudo systemctl restart proyecto_2`.
- Si el problema fue de datos: restaurar el último respaldo con `scripts/restore_db.sh` (ver `docs/mantenimiento.md`).

## 7. Lista de comprobación antes de entregar

- [ ] `mvn clean package` sin errores y con todas las pruebas en verde.
- [ ] `.env` y `proyecto_2.env` **no** están en GitHub.
- [ ] Claves del administrador y de la base de datos cambiadas.
- [ ] `docker compose ps` o `systemctl status` muestran el servicio activo.
- [ ] `smoke_test.sh` en OK.
- [ ] Datos de demostración cargados para las capturas.
