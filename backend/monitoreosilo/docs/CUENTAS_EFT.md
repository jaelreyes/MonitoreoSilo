# Cuentas de MonitoreoSilo

## Preparación segura

Desde la raíz del repositorio en PowerShell, selecciona Java 21 para esta terminal y compila el backend. Ajusta la ubicación si utilizas otro equipo. Antes de ejecutar el JAR configura DB_USER, DB_PASSWORD y SPRING_DATASOURCE_URL según el [README](../../../README.md).

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
Set-Location backend/monitoreosilo
.\mvnw.cmd package
```

Las pruebas usan H2 en memoria y desactivan la carga de datos demo. El JAR usa la configuración de MariaDB. No apuntes las pruebas a la base real.

### Base existente

1. Detén el backend y crea un respaldo verificable. Trabaja primero con una copia aislada de MariaDB.
2. Revisa la base seleccionada, la versión de MariaDB, la definición de usuarios, las claves foráneas y los índices con `SELECT DATABASE(), VERSION()`, `SHOW CREATE TABLE usuarios` y `SHOW INDEX FROM usuarios`. Si existe un índice único equivalente para rut, omite la creación redundante del índice en la copia revisada del script. Si hay restricciones de rol adicionales, revísalas antes de proceder.
3. En la copia, utiliza un cliente MariaDB que admita DELIMITER y bloques anónimos para ejecutar [05_cuentas_eft.sql](../../sql/05_cuentas_eft.sql). El script requiere RUT normalizados, sin duplicados, e id_granja BIGINT con signo. Si se detiene, revisa la incompatibilidad sin borrar datos. El DDL hace commit implícito.
4. Comprueba que el total de usuarios coincide, que las cuentas anteriores están activas y que los privilegios de los tres roles originales se mantienen.
5. Para la base original se necesita autorización expresa antes de ejecutar la migración. Hibernate tiene ddl-auto=none. El esquema anterior requiere la migración antes del arranque. Para una instalación vacía se requiere crear el esquema de base y una granja primero.

### Primera cuenta de administración

Con la aplicación normal detenida, configura la conexión de Spring para la copia ya migrada mediante la configuración local protegida. Verifica el destino, usa una sola instancia y una granja existente. Desde una terminal interactiva ejecuta lo siguiente dentro de backend/monitoreosilo.

```powershell
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none --app.demo.enabled=false --app.admin.inicial=true
```

Introduce nombre, RUT válido, ID de granja y contraseña dos veces. La consola oculta la contraseña. El inicializador no acepta una segunda alta si ya existe un administrador y no expone un endpoint web. Si la consola no es interactiva se cancela. No incluyas secretos en argumentos, código, capturas ni Git.

Después inicia normalmente contra la misma copia migrada.

```powershell
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --app.demo.enabled=false
```

Crea otra cuenta ADMINISTRADOR con un titular distinto para la recuperación cruzada. Nadie puede emitirse un código a sí mismo. La granja de un administrador es una asociación técnica y no concede acceso operativo.

## Contrato para Android

Todas las rutas parten de `/api`. Utiliza JSON y Authorization Bearer en rutas autenticadas. Mantén los datos sensibles fuera de logs, Room y argumentos de navegación. Para un despliegue fuera del entorno local usa HTTPS.

| Método y ruta | Cuerpo o resultado | Acceso |
|---|---|---|
| POST /auth/login | rut, password → 200 con perfil de sesión y token, 401 genérico en rechazo | Público |
| POST /auth/registro | nombre, rut, password → 202 vacío también para duplicados válidos | Público |
| POST /auth/recuperacion/solicitar | rut → 202 vacío, incluso si no existe | Público |
| POST /auth/recuperacion/confirmar | rut, codigo, nueva → 204 | Público con código |
| POST /auth/logout | 204 | Autenticado |
| GET /usuarios/me | 200 Perfil | Titular |
| PUT /usuarios/me | nombre → 200 Perfil | Titular |
| PUT /usuarios/me/password | actual, nueva → 204 y revocación de todas las sesiones | Titular |
| GET /admin/usuarios | 200 lista de Perfil | ADMINISTRADOR |
| GET /admin/granjas | 200 lista de id y nombre para asignar | ADMINISTRADOR |
| POST /admin/usuarios | nombre, rut, password, rol, idGranja → 201 Perfil activo | ADMINISTRADOR |
| PUT /admin/usuarios/{id} | nombre, rol, idGranja → 200 Perfil | ADMINISTRADOR distinto del titular |
| PATCH /admin/usuarios/{id}/estado | activa (booleano) → 200 Perfil | ADMINISTRADOR distinto del titular |
| GET /admin/recuperaciones | 200 lista de perfiles con solicitud pendiente | ADMINISTRADOR |
| POST /admin/usuarios/{id}/recuperacion | identidadVerificada=true → 200 con codigo y vence (UTC) | Otro ADMINISTRADOR |
| PUT /alertas/{id}/marcar-leida | Sin cuerpo → 200 alerta actualizada | OPERARIO de la granja o SUPERVISOR |

Perfil contiene id, rut, nombre, rol, idGranja y estado. En la lista administrativa idGranja puede ser nulo. Android usa PerfilDto para las cuentas y conserva UsuarioDto para el inicio de sesión. GET /usuarios y GET /usuarios/{id} siguen limitados al titular.

Las altas nuevas validan RUT chileno con dígito verificador, nombre de 2 a 100 caracteres y contraseña de al menos 8 caracteres con letras y números, hasta 72 bytes UTF-8. Las cuentas históricas conservan el acceso anterior.

### Aprobación y recuperación

- El registro público crea OPERARIO PENDIENTE sin granja. Antes de activar, verifica la identidad por un canal interno ya conocido y confirma que el titular inició la solicitud. Asigna granja y rol mediante PUT, luego activa mediante PATCH. No otorgues privilegios a una solicitud sin verificar.
- Los estados son ACTIVA, PENDIENTE y DESACTIVADA. Solo acceden cuentas activas con granja y rol. Editar permisos, cambiar estado o contraseña y completar recuperación invalidan sesiones y solicitudes del usuario.
- La solicitud de recuperación dura 24 horas. El administrador verifica al titular presencialmente o por un canal corporativo conocido, comprueba su identidad y entrega el código en privado. La API solo muestra el código al emitirlo. Caduca en 10 minutos, admite 5 intentos y se consume una sola vez. Repetir la solicitud pública no reinicia los intentos. Tras agotar el límite o vencer se solicita otro código.
- Las solicitudes y las huellas de los códigos permanecen en memoria, como las sesiones. Tras un reinicio se requiere volver a iniciar sesión o solicitar recuperación. El diseño asume una sola instancia.
- En Android trata 202 y 204 como respuestas sin cuerpo. Maneja 400 para validación, 401 para sesión inválida, 403 para permisos y 409 para conflictos. Tras cambiar contraseña vuelve al login. Actualiza Room y el estado de sesión al editar el nombre.
- Android reconoce ADMINISTRADOR en Room y utiliza navegación independiente para ese rol. Al ingresar cancela las revisiones operativas. Usa el APK debug de esta etapa, ya que el APK anterior aún usa la ruta antigua de alertas. Consulta la [guía de pruebas y migración](GUIA_PRUEBAS_EFT.md).
