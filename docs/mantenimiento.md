# Plan y procedimientos de mantenimiento

## 1. Tipos de mantenimiento

| Tipo | Qué incluye | Cómo se automatiza |
|---|---|---|
| Preventivo | Respaldos, verificación de respaldos, rotación y limpieza de logs, chequeo de salud | Cron jobs (sección 2) |
| Correctivo | Corregir errores detectados por alertas o usuarios | Flujo de ramas y *pull request* en GitHub + `deploy.sh` con rollback |
| Adaptativo | Cambios de IGV, nuevas categorías, nuevos reportes | `sportzone.igv` en `application.properties`; nuevas versiones con `deploy.sh` |
| Perfectivo | Mejoras de rendimiento y de interfaz | Guiado por las métricas del plan de monitoreo |

## 2. Tareas programadas (cron)

Instalar con `crontab -e` usando `deploy/crontab.example`. Los scripts leen su configuración de `/etc/proyecto_2/proyecto_2.env`
(o de `.env` junto al proyecto) y escriben en `/var/log/proyecto_2/mantenimiento.log`.

| Horario | Script | Qué hace |
|---|---|---|
| Diario 02:00 | `backup_db.sh` | `mysqldump` consistente (`--single-transaction`), comprimido con gzip, verificado (íntegro y con las 7 tablas), checksum SHA-256 y rotación a 14 días. Si falla, no deja archivos parciales y registra ERROR |
| Domingo 04:00 | `verify_backup.sh` | Restaura el último respaldo en una base temporal, cuenta las tablas y la elimina: prueba real de recuperación |
| Cada 5 min | `healthcheck.sh` | Consulta `/actuator/health`; tras 2 fallos seguidos reinicia el servicio (si `AUTO_RESTART=true`) |
| Diario 07:00 | `reporte_stock_bajo.sh` | Genera `stock_bajo_AAAAMMDD.csv` con los productos bajo su mínimo |
| Domingo 03:30 | `limpiar_logs.sh` | Comprime logs de más de 7 días, elimina los de más de 60 y reporta el uso de disco |

Estado de los scripts: probados con simulaciones de `mysql`/`mysqldump` (respaldo, rotación, restauración, verificación,
reporte, limpieza, falla de `mysqldump` sin dejar parciales y rechazo de respaldos alterados). Falta probarlos con su MySQL real:
ver el procedimiento de la sección 5.

**Con Docker:** definir `DB_CONTAINER=proyecto2-db` en el `.env`; los mismos scripts usan `docker exec` en vez del cliente local.
**En Windows:** `scripts/windows/backup_db.ps1` y `registrar_tareas.ps1` (Programador de tareas) cumplen la misma función (sin probar).
Para demostrar cron en Windows se puede usar WSL2 (Ubuntu) o una máquina virtual.

## 3. Procedimiento de respaldo manual
```bash
./scripts/backup_db.sh
ls -lh /var/backups/proyecto_2/            # archivo .sql.gz y su .sha256
```

## 4. Procedimiento de restauración (recuperación ante desastres)
1. Detener la aplicación para que nadie escriba: `sudo systemctl stop proyecto_2` (o `docker compose stop app`).
2. Elegir el respaldo: `ls -1t /var/backups/proyecto_2 | head`.
3. Restaurar: `./scripts/restore_db.sh /var/backups/proyecto_2/proyecto_2_db_AAAAMMDD_HHMMSS.sql.gz`
   (verifica el checksum, pide confirmar escribiendo `SI` y recarga la base).
4. Iniciar la aplicación y correr `./scripts/smoke_test.sh`.
5. Registrar el incidente: fecha, causa, respaldo usado y datos perdidos (diferencia entre el último respaldo y la falla).
Objetivos: pérdida máxima de datos (RPO) = 24 h; tiempo de recuperación (RTO) = 30 min.

## 5. Prueba del procedimiento (evidencia)
```bash
./scripts/backup_db.sh                     # 1. crear respaldo
./scripts/verify_backup.sh                 # 2. debe terminar con "Verificación CORRECTA: 7 tablas"
# 3. simular el desastre y recuperar
mysql -u root -p -e "DELETE FROM proyecto_2_db.detalle_venta; DELETE FROM proyecto_2_db.venta;"
./scripts/restore_db.sh <último_respaldo>  # 4. restaurar
# 5. comprobar en la aplicación que las ventas volvieron
```
Adjuntar capturas de cada paso y del contenido de `mantenimiento.log`.

## 6. Datos de demostración
`mysql -u root -p proyecto_2_db < scripts/sql/datos_demo.sql` carga 12 productos y 3 clientes (repetible, no duplica).

## 7. Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| La aplicación no arranca en `prod` con «Could not resolve placeholder 'ADMIN_PASSWORD'» | Falta una variable obligatoria | Definirla en `/etc/proyecto_2/proyecto_2.env` |
| `Communications link failure` al arrancar | MySQL apagado o clave incorrecta | `systemctl status mysql`; revisar `DB_URL`, `DB_USER`, `DB_PASSWORD` |
| Cuenta bloqueada tras varios intentos | Protección contra fuerza bruta | Esperar 15 min o reiniciar la aplicación |
| `backup_db.sh` falla con «Access denied» | Usuario sin permisos de lectura | Otorgar `SELECT, LOCK TABLES, SHOW VIEW, TRIGGER` al usuario de respaldo |
| `healthcheck.sh` reinicia en bucle | Arranque lento o fallo real | Revisar `error.log`; aumentar el intervalo; desactivar `AUTO_RESTART` mientras se investiga |
| Estilos o cambios de HTML no se ven | Caché de plantillas | Ejecutar con `THYMELEAF_CACHE=false` o perfil `dev` |

## 8. Calendario de mantenimiento recomendado
- **Diario:** revisar Grafana y el reporte de stock bajo.
- **Semanal:** revisar `mantenimiento.log` (respaldos y verificaciones correctos), errores y logins fallidos.
- **Mensual:** actualizar dependencias (`mvn versions:display-dependency-updates`), repetir `mvn -Pseguridad verify`,
  probar una restauración completa y revisar espacio en disco.
