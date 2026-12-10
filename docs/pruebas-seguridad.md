# Reporte de pruebas de seguridad

Alcance: aplicación web proyecto_2 (autenticación, autorización, entrada de datos, sesión, configuración, dependencias, logs).
Referencia: OWASP Top 10 (2021). Herramientas: pruebas automatizadas (JUnit + MockMvc), revisión de código, `curl`,
OWASP Dependency-Check (Maven) y, de forma opcional, OWASP ZAP.

## 1. Hallazgos de la revisión y correcciones aplicadas

| ID | Hallazgo (versión del Avance 03) | Riesgo | Corrección implementada | Dónde |
|---|---|---|---|---|
| H-01 | La clave del administrador tenía un valor por defecto en `application.properties` | Media | En el perfil `prod` no hay valor por defecto: si falta `ADMIN_PASSWORD` o `DB_PASSWORD` la aplicación no arranca | `application-prod.properties` |
| H-02 | Sin defensa contra fuerza bruta en el login | Alta | Bloqueo de 15 min tras 5 fallos seguidos por usuario; cada intento queda en el log de auditoría y en una métrica | `LoginAttemptService`, `AuditoriaLoginListener` |
| H-03 | Sin cabeceras de seguridad HTTP | Media | `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy` | `SecurityConfig` |
| H-04 | Cookie de sesión sin flags ni caducidad explícitos | Media | `HttpOnly`, `SameSite=Lax`, `Secure` configurable (`COOKIE_SECURE`), caducidad 30 min y cierre de sesión que invalida la sesión | `application.properties`, `SecurityConfig` |
| H-05 | Política de contraseñas solo por longitud | Baja | Mínimo 8 caracteres con letras y números | `UsuarioService` |
| H-06 | Datos escritos por el usuario llegaban sin filtrar a los logs (inyección de líneas, CWE-117) | Baja | `Logs.limpio()` neutraliza saltos de línea y limita la longitud | `util/Logs`, `RequestLogFilter` |
| H-07 | Al agregar monitoreo, los endpoints de Actuator quedarían expuestos | Alta | `/actuator/health` público; el resto solo para ADMIN o desde la red local/privada; Nginx lo bloquea hacia internet | `SecurityConfig`, `deploy/nginx.conf` |
| H-08 | Las reglas de autorización no tenían pruebas automáticas | Media | Suite `SecurityRulesTest` que se ejecuta en cada `mvn test` | `SecurityRulesTest` |
| H-09 | Parámetros mal formados (`/ventas/abc`) respondían 500 y registraban ERROR | Baja | Responden 400 y se registran como WARN; el 403 y el 404 muestran una página clara | `GlobalExceptionHandler`, `error.html` |

Controles que ya existían y se mantienen: contraseñas con BCrypt, consultas SQL parametrizadas (JdbcTemplate), CSRF activo,
Thymeleaf escapa el HTML por defecto (mitiga XSS), validación en el servidor, precios y totales calculados por el servidor,
trazas de error ocultas (`server.error.include-stacktrace=never`).

## 2. Cobertura frente a OWASP Top 10

| OWASP 2021 | Control | Prueba |
|---|---|---|
| A01 Control de acceso roto | Roles ADMIN / VENDEDOR por ruta | `SecurityRulesTest` (403 en rutas de administrador), caso M-05 |
| A02 Fallas criptográficas | BCrypt; cookie `Secure` y HTTPS con Nginx | `UsuarioServiceSeguridadTest`, caso M-09 |
| A03 Inyección | SQL parametrizado; salida HTML escapada | Casos M-01 y M-02 |
| A04 Diseño inseguro | Totales y stock validados en el servidor; transacción con bloqueo de filas | `VentaServiceTest`, `VentaIntegracionTest`, caso M-06 |
| A05 Configuración incorrecta | Cabeceras, Actuator restringido, sin trazas | `SecurityRulesTest`, caso M-07 |
| A06 Componentes vulnerables | OWASP Dependency-Check | `mvn -Pseguridad verify` (sección 4) |
| A07 Fallas de autenticación | Bloqueo por intentos, política de contraseñas, caducidad de sesión | `LoginAttemptServiceTest`, caso M-04 |
| A08 Integridad de datos | Token CSRF en todos los formularios | `SecurityRulesTest`, caso M-08 |
| A09 Registro y monitoreo | Log de auditoría, `requestId`, métricas de login | Caso M-10 |
| A10 SSRF | No aplica (la aplicación no llama a URLs externas) | n/a |

## 3. Casos manuales (completar con los resultados reales y adjuntar capturas)

Ejecutar con la aplicación en marcha (`http://localhost:8080`).

| ID | Prueba | Cómo hacerla | Resultado esperado | Resultado obtenido | Evidencia |
|---|---|---|---|---|---|
| M-01 | Inyección SQL en búsqueda | En Productos buscar `' OR '1'='1` | Sin error y sin listar todo; se trata como texto | | captura |
| M-02 | XSS almacenado | Crear un producto con nombre `<script>alert(1)</script>` | Se muestra como texto; no se ejecuta | | captura |
| M-03 | Acceso sin sesión | Abrir `/productos` en ventana privada | Redirige a `/login` | | captura |
| M-04 | Fuerza bruta | 5 intentos con clave incorrecta y luego la correcta | Cuenta bloqueada 15 min; aparece «Login fallido … bloqueado=true» en `auditoria.json.log` | | captura + línea del log |
| M-05 | Escalada de privilegios | Con un VENDEDOR abrir `/usuarios`, `/reportes` y `/categorias` | Página «Acceso restringido» (403) | | captura |
| M-06 | Manipulación de la venta | Con las herramientas del navegador cambiar la cantidad a `-3` o a un valor mayor al stock | El servidor rechaza con mensaje; el stock no cambia | | captura |
| M-07 | Cabeceras y errores | `curl -I http://localhost:8080/login` y abrir `/ventas/abc` | Cabeceras de seguridad presentes; error 400 sin traza | | salida del comando |
| M-08 | CSRF | Reenviar un formulario sin el campo `_csrf` (por ejemplo con `curl -X POST`) | 403 | | salida del comando |
| M-09 | Cookie de sesión | Herramientas del navegador → Aplicación → Cookies | `HttpOnly` marcada y `SameSite=Lax` | | captura |
| M-10 | Trazabilidad | Hacer login y una venta; abrir `logs/auditoria.json.log` | Líneas de «Login exitoso» y «Venta registrada» con usuario | | captura |
| M-11 | Actuator | `curl http://localhost:8080/actuator/prometheus` desde otra PC o a través de Nginx | 403 / 404; solo responde desde localhost | | salida del comando |

## 4. Análisis de dependencias (A06)

```bash
mvn -Pseguridad verify            # genera target/dependency-check-report.html
```
Notas: la primera ejecución descarga la base de vulnerabilidades (varios minutos; con una clave gratuita de la NVD es más rápida:
`-Dnvd.api.key=TU_CLAVE`). El build falla si encuentra una vulnerabilidad con CVSS ≥ 9. Adjuntar el reporte y, para cada hallazgo
de severidad alta, indicar la versión corregida o la justificación de por qué no aplica.

## 5. Riesgos residuales (declarar en el informe)

- El contador de intentos de login vive en memoria: se reinicia con la aplicación y no se comparte entre varias instancias.
  Además, quien conozca un correo puede bloquearlo 15 minutos (compromiso aceptado a cambio de frenar la fuerza bruta).
- No hay autenticación de dos factores.
- HTTPS depende del despliegue (Nginx + certificado); en desarrollo se usa HTTP.
- `style-src 'unsafe-inline'` en la CSP, necesario por los estilos en línea de las barras del gráfico y del medidor de stock.
- El reporte de Dependency-Check debe repetirse antes de cada entrega.
