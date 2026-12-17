# MonitoreoSilo — Documentación de endpoints REST

**URL base local:** `http://localhost:8080`
**Backend** Java 21, Spring Boot y MariaDB.
**Autenticación** Bearer excepto login, registro y los dos pasos públicos de recuperación.

Para instalar, consultar los cuatro roles y revisar la ejecución de las pruebas, ver el [README](../../../README.md).

## Cómo autenticarse

1. Ejecutar el backend en IntelliJ.
2. En Postman, hacer `POST http://localhost:8080/api/auth/login` con el cuerpo JSON de abajo.
3. Copiar el valor de `token` de la respuesta.
4. En las demás solicitudes, ir a **Authorization → Bearer Token** y pegar el token, o agregar `Authorization: Bearer <TOKEN>`.
5. Para solicitudes con cuerpo, usar **Body → raw → JSON** (`Content-Type: application/json`).

**Login — POST `/api/auth/login`** (sin token)

```json
{
  "rut": "RUT_DEL_USUARIO",
  "password": "CONTRASEÑA_DEL_USUARIO"
}
```

Respuesta `200 OK`: objeto con `id`, `rut`, `nombre`, `rol`, `idGranja` y `token`.

## Rutas originales y operaciones de silos

| Módulo | Método | Endpoint | Descripción | Acceso / permiso |
|---|---|---|---|---|
| Autenticación | POST | `/api/auth/login` | Iniciar sesión y obtener token | Público |
| Autenticación | POST | `/api/auth/logout` | Revocar sesión | Autenticado |
| Granjas | GET | `/api/granjas` | Listar granjas visibles | Autenticado, filtrado por granja/rol |
| Granjas | GET | `/api/granjas/{id}` | Consultar granja | Acceso a la granja |
| Silos | GET | `/api/silos` | Listar silos visibles | Autenticado, filtrado por granja/rol |
| Silos | GET | `/api/silos/{id}` | Consultar silo | Acceso a la granja del silo |
| Silos | GET | `/api/silos/granja/{idGranja}` | Silos de una granja | Acceso a la granja |
| Silos | POST | `/api/silos` | Crear silo | Solo JEFATURA **(nuevo)** |
| Silos | PUT | `/api/silos/{id}` | Editar silo | Solo JEFATURA **(nuevo)** |
| Silos | DELETE | `/api/silos/{id}` | Eliminar silo sin historial | Solo JEFATURA **(nuevo)** |
| Usuarios | GET | `/api/usuarios` | Consultar usuario autenticado en lista | Autenticado |
| Usuarios | GET | `/api/usuarios/{id}` | Consultar usuario por ID | Solo el propio usuario |
| Movimientos | GET | `/api/movimientos` | Listar movimientos visibles | Autenticado, filtrado por silo/granja |
| Movimientos | GET | `/api/movimientos/silo/{idSilo}` | Movimientos de un silo | Acceso al silo |
| Movimientos | POST | `/api/movimientos` | Registrar movimiento | Solo OPERARIO |
| Alertas | GET | `/api/alertas` | Listar alertas visibles | Autenticado, filtrado por silo/granja |
| Alertas | GET | `/api/alertas/no-leidas` | Listar alertas no leídas | Autenticado, filtrado por silo/granja |
| Alertas | PUT | `/api/alertas/{id}/marcar-leida` | Marcar alerta como leída | OPERARIO o SUPERVISOR con acceso al silo |
| Seguimientos | GET | `/api/seguimientos/silo/{idSilo}` | Listar seguimientos del silo | Acceso al silo |
| Seguimientos | POST | `/api/seguimientos` | Crear seguimiento | Permiso verificado por `SeguimientoService` |
| Seguimientos | PUT | `/api/seguimientos/{id}/cerrar` | Cerrar seguimiento | Permiso verificado por `SeguimientoService` |

Estas 21 operaciones se complementan con 13 rutas nuevas documentadas en [Cuentas EFT](CUENTAS_EFT.md). El administrador solo accede a su perfil, la sesión y las rutas de administración. Las granjas asignables se consultan en `GET /api/admin/granjas`.

## Detalle y ejemplos por módulo

### 1. Autenticación

**POST `/api/auth/login`** — JSON: `{"rut":"RUT_DEL_USUARIO","password":"CONTRASEÑA"}`. Retorna `200 OK` con token, `400` si faltan campos, `401` si credenciales incorrectas, `409` si falta rol o granja.

**POST `/api/auth/logout`** — Requiere `Authorization: Bearer <TOKEN>`. Sin body. Retorna `204 No Content`.

### 2. Granjas

**GET `/api/granjas`** — Lista las granjas que el usuario puede consultar.

**GET `/api/granjas/{id}`** — Devuelve una granja existente a la que el usuario tiene acceso. Ejemplo: `GET /api/granjas/1`.

### 3. Silos

**GET `/api/silos`** — Lista los silos visibles para el usuario.

**GET `/api/silos/{id}`** — Consulta un silo. Ejemplo: `GET /api/silos/13`.

**GET `/api/silos/granja/{idGranja}`** — Lista los silos de una granja. Ejemplo: `GET /api/silos/granja/1`.

**POST `/api/silos`** — Solo JEFATURA. Crea un silo; `idGranja` debe existir. Respuesta esperada: `201 Created` y el objeto creado, con ID asignado.

```json
{
  "idGranja": 1,
  "codigo": "SILO-PRUEBA-01",
  "tipoAlimento": "Maíz",
  "capacidadTotal": 10000,
  "nivelActual": 5000
}
```

**PUT `/api/silos/{id}`** — Solo JEFATURA. Edita código, tipo de alimento y capacidad; mantiene la granja y el nivel actual. Ejemplo: `PUT /api/silos/13`. Respuesta esperada: `200 OK`.

```json
{
  "codigo": "SILO-PRUEBA-EDITADO",
  "tipoAlimento": "Trigo",
  "capacidadTotal": 12000
}
```

**DELETE `/api/silos/{id}`** — Solo JEFATURA. Sin body. Ejemplo: `DELETE /api/silos/13`. Respuesta esperada: `204 No Content`. Si el silo tiene movimientos, alertas o seguimientos, el controlador implementado rechaza la eliminación con `409 Conflict`. **No probar con silos reales que deban conservarse.**

### 4. Usuarios

**GET `/api/usuarios`** — Retorna una lista que contiene solo al usuario autenticado, no un listado de todas las cuentas.

**GET `/api/usuarios/{id}`** — Consulta el usuario autenticado por su propio ID; otro ID produce `403 Forbidden`.

El titular actualiza nombre y contraseña en `/api/usuarios/me` y `/api/usuarios/me/password`. La gestión de cuentas ajenas utiliza [las rutas administrativas](CUENTAS_EFT.md).

### 5. Movimientos

**GET `/api/movimientos`** — Lista movimientos de los silos visibles.

**GET `/api/movimientos/silo/{idSilo}`** — Lista movimientos de un silo. Ejemplo: `GET /api/movimientos/silo/1`.

**POST `/api/movimientos`** — Solo OPERARIO. Recibe un objeto `Movimiento`. El backend establece automáticamente `idUsuario` con el usuario autenticado y rechaza registrar movimientos a nombre de otro usuario. Para armar el JSON exacto de esta operación hay que respetar los campos y enumeraciones del modelo `Movimiento` y las validaciones de `MovimientoService`.

### 6. Alertas

**GET `/api/alertas`** — Lista alertas de silos visibles.

**GET `/api/alertas/no-leidas`** — Lista alertas pendientes de lectura de silos visibles.

**PUT `/api/alertas/{id}/marcar-leida`** — Marca la alerta como leída. Sin body. Ejemplo: `PUT /api/alertas/1/marcar-leida`. JEFATURA no puede realizar esta acción; el usuario debe tener acceso al silo.

### 7. Seguimientos

**GET `/api/seguimientos/silo/{idSilo}`** — Lista seguimientos del silo, ordenados por fecha e ID descendentes.

**POST `/api/seguimientos`** — Crea un seguimiento. El controlador recibe los campos siguientes; los valores válidos de `tipo` y las reglas de acceso dependen del modelo y servicio:

```json
{
  "idSilo": 1,
  "tipo": "VALOR_VALIDO_DEL_ENUM",
  "descripcion": "Descripción del seguimiento",
  "fechaProgramada": "2026-11-20T10:00:00",
  "cantidadProgramada": 1000
}
```

**PUT `/api/seguimientos/{id}/cerrar`** — Cierra un seguimiento; el servicio valida permisos y condiciones. Ejemplo: `PUT /api/seguimientos/1/cerrar`.

```json
{
  "respuesta": "Seguimiento realizado"
}
```

## Códigos HTTP habituales

| Código | Significado |
|---|---|
| `200 OK` | Consulta, edición o acción completada |
| `201 Created` | Silo creado |
| `204 No Content` | Eliminación o cierre de sesión sin contenido de respuesta |
| `400 Bad Request` | Datos inválidos o incompletos |
| `401 Unauthorized` | Token ausente, inválido o sesión vencida; o credenciales incorrectas en login |
| `403 Forbidden` | Usuario autenticado sin permiso |
| `404 Not Found` | Recurso inexistente |
| `409 Conflict` | Conflicto de reglas, por ejemplo intentar eliminar un silo con historial |

## Notas importantes

- Las reglas se aplican en SecurityConfig, AccesoApi, los controladores y sus servicios.
- El detalle de autorización de creación y cierre de seguimientos no se determina solamente a partir del controlador: se delega a `SeguimientoService`.
- Las escrituras de silos requieren JEFATURA.
- En un emulador Android, `localhost` apunta al emulador, no al PC. La URL para Retrofit se configura según el dispositivo y la red; no sustituir la configuración que ya funcionaba sin revisarla.
