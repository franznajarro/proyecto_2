# Plan y resultados de pruebas de software

Proyecto: sistema web de gestión de productos, inventario y ventas (proyecto_2).
Herramientas: JUnit 5, Mockito, Spring Boot Test / MockMvc, Spring Security Test, Testcontainers (MySQL 8.4), JaCoCo.

## 1. Estrategia (pirámide de pruebas)

| Nivel | Qué valida | Dónde está | Necesita BD |
|---|---|---|---|
| Unitarias | Reglas de negocio de cada servicio con los DAO simulados (Mockito) | `src/test/.../service`, `.../util`, `.../config`, `.../security/LoginAttemptServiceTest` | No |
| De seguridad | Autorización por rol, CSRF, cabeceras, Actuator, política de contraseñas, bloqueo de login | `SecurityRulesTest`, `LoginAttemptServiceTest`, `UsuarioServiceSeguridadTest`, `LogsTest` | No |
| De integración | SQL real, transacción de venta, bloqueo de filas con ventas simultáneas | `integration/VentaIntegracionTest` | Sí (Docker) |
| Funcionales / aceptación | Flujos completos desde el navegador | Casos manuales de la sección 4 | Sí |
| Humo (post-despliegue) | La aplicación desplegada responde y está sana | `scripts/smoke_test.sh` | Sí |

Las pruebas siguen un enfoque TDD en la lógica crítica: primero se escribió el caso (por ejemplo «rechaza stock insuficiente y no guarda nada») y luego la regla que lo satisface.

## 2. Qué cubre cada clase de prueba

| Clase | Casos principales |
|---|---|
| `VentaServiceTest` | Subtotal, IGV 18 % y total calculados en el servidor; descuento de stock; consolidación de líneas repetidas; stock insuficiente no guarda nada; cantidad 0 o negativa; producto inactivo; venta sin productos; fallo al descontar stock revierte |
| `ProductoServiceTest` | Normaliza código y precio; rechaza precio ≤ 0, stock negativo y código duplicado; estados AGOTADO / BAJO / SUFICIENTE |
| `ClienteServiceTest` | DNI (8) y RUC (11); formato de teléfono y correo; documento duplicado; alta y actualización |
| `CategoriaServiceTest` | Nombre obligatorio y único; actualización sin chocar consigo misma; estado de categoría inexistente |
| `UsuarioServiceTest` / `UsuarioServiceSeguridadTest` | Hash BCrypt, correo válido y único, contraseña con letras y números, roles permitidos, el administrador no puede desactivarse a sí mismo |
| `ReporteServiceTest` | Resumen semanal con porcentajes relativos; Excel válido (.xlsx) y contador de exportaciones |
| `ExcelUtilTest` | Cabeceras, filas y tipos numéricos del archivo generado con Apache POI |
| `MetricasTest` | Contadores de ventas, logins y stock insuficiente; medidores del inventario |
| `LoginAttemptServiceTest` | Bloqueo tras 5 fallos, desbloqueo por tiempo, independencia entre usuarios |
| `SecurityRulesTest` | Redirección al login, 403 para VENDEDOR en rutas de ADMIN, CSRF obligatorio, cabeceras de seguridad, Actuator restringido |
| `LogsTest` | Neutralización de saltos de línea en logs |
| `VentaIntegracionTest` | Venta real descuenta stock en MySQL; no se vende más del stock; **dos ventas simultáneas del último ítem: solo una se confirma y el stock nunca queda negativo** |

## 3. Cómo ejecutarlas

```bash
mvn test                      # unitarias y de seguridad (la de integración se omite si no hay Docker)
mvn test -Dtest=VentaServiceTest
mvn verify                    # igual que test + empaqueta
```
- Cobertura: tras `mvn test` abrir `target/site/jacoco/index.html`. Objetivo del equipo: ≥ 60 % en `service` y `security`.
- Para que corra la prueba de integración hay que tener Docker Desktop encendido; si no, JUnit la marca como *skipped*.

**Evidencias a adjuntar:** captura de la consola con `Tests run: N, Failures: 0, Errors: 0`; captura del reporte JaCoCo; archivos `target/surefire-reports/*.txt`.

## 4. Casos funcionales manuales (aceptación)

Datos: ejecutar `scripts/sql/datos_demo.sql` (productos, clientes). Usuario: `admin@sportzone.pe`.

| ID | Caso | Pasos | Resultado esperado | Resultado obtenido |
|---|---|---|---|---|
| F-01 | Login correcto | Ingresar admin y su clave | Redirige a Inicio | |
| F-02 | Login incorrecto | Clave errónea | Mensaje de error, sin pistas sobre qué falló | |
| F-03 | Crear producto | Productos → Agregar | Aparece en el catálogo y en Inventario | |
| F-04 | Producto duplicado | Repetir el mismo código | Mensaje «Ya existe un producto con el código…» | |
| F-05 | Venta correcta | Nueva venta: 2 productos, cliente Consumidor Final | Comprobante con subtotal, IGV 18 % y total; stock descontado | |
| F-06 | Stock insuficiente | Cantidad mayor al stock | Aviso en pantalla y el servidor rechaza si se fuerza | |
| F-07 | Alerta de stock bajo | Vender hasta llegar al mínimo | El producto aparece en Inicio y en Inventario → Con alertas | |
| F-08 | Exportar Excel | Reportes → Ventas a Excel | Se descarga `.xlsx` que abre en Excel con los datos | |
| F-09 | Permisos | Entrar como VENDEDOR y abrir `/usuarios` | Página «Acceso restringido» | |
| F-10 | Desactivar usuario | Usuarios → Desactivar | Esa cuenta ya no puede iniciar sesión | |
