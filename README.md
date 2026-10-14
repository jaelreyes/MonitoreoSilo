# Monitoreo de Silos

Aplicación Android para consultar el alimento disponible por granja y silo, registrar cargas, descargas y consumos, revisar históricos y recibir avisos de cambios de estado. Apoya la consulta en terreno y la planificación de reposiciones.

Proyecto académico de **Desarrollo de Aplicaciones Móviles — DSY1105**, basado en el caso **Monitoreo de alimento en silos**. Utiliza exclusivamente datos ficticios de demostración.

## Autora

**Jael Reyes**. 

## Funcionalidades

- Inicio de sesión con RUT y contraseña, validaciones por campo y opción de mostrar u ocultar la contraseña.
- Ayuda de acceso mediante “¿Olvidaste tu contraseña?”. Informa cómo contactar al administrador; no restablece contraseñas ni envía solicitudes.
- Autenticación de la API mediante credenciales Bearer y permisos por rol y granja en el backend.
- Restauración de sesión vigente sin guardar la contraseña del usuario en el teléfono.
- Cierre automático y regreso al login cuando el servidor rechaza la credencial o vence el límite local de sesión.
- Inicio y navegación según el rol, con barra inferior en vertical y menú lateral accesible mediante ☰. En horizontal se utiliza una barra superior compacta, sin panel fijo ni barra inferior.
- Selección de granja en Silos y Alertas para Supervisor y Jefatura. Operario consulta su granja asignada.
- Búsqueda de silos por código y filtros Todos, Crítico, Advertencia y Normal.
- Consulta de capacidad, alimento disponible, porcentaje, estado y última actualización del silo.
- Registro de movimientos con validación de cantidad, capacidad y existencias.
- Formulario y pantalla de confirmación que comparten el mismo ViewModel. Volver a editar conserva los datos.
- Confirmación de éxito al volver al detalle del silo.
- Historial con niveles anterior y posterior, ordenado desde el más reciente, con filtros combinados por tipo y fechas.
- Alertas de advertencia, nivel crítico y recuperación a normal; filtros Todas, Pendientes y Leídas, y marcado como leídas.
- Actualización de Alertas al entrar y cada 30 segundos mientras la pantalla está activa.
- Notificaciones locales mediante WorkManager, con apertura del detalle del silo.
- Resumen por granja o silo: alimento disponible, capacidad, estados y movimientos de los últimos siete días.
- Exportación y apertura de reportes PDF mediante los recursos de Android.
- Persistencia local con Room y consulta de datos guardados cuando el backend no está disponible, durante una sesión vigente.
- Distribuciones adaptables, controles desplazables y ajustes para texto grande.

## Roles y permisos

|     Rol    |             Consulta                                 |    Registro de movimientos   |           Reportes              |
|     ---    |              ---                                     |              ---             |             ---                 |
|   Operario |     Su granja, silos, alertas e historial            |        En su granja          |        Sin acceso a Resumen     |
|  Supervisor|    Distintas granjas, silos, alertas e historial     |        No permitido          |        Sin acceso a Resumen     |
|   Jefatura |    Distintas granjas, silos, alertas e historial     |     En distintas granjas     | Resumen y PDF por granja o silo |

La selección realizada en Silos y Alertas se comparte con la granja activa de navegación y las revisiones de notificaciones. La selección dentro de Resumen es independiente.

El backend comprueba los permisos; ocultar botones en Android no sustituye esa autorización. El usuario de un movimiento debe corresponder a la credencial autenticada.

No se implementó una interfaz de administración para crear granjas, silos o usuarios. Los datos se preparan en el entorno académico. Los endpoints de modificación directa retirados por la configuración de seguridad no forman parte del flujo de la app.

## Tecnologías y arquitectura

| Capa | Tecnologías |
| --- | --- |
| Android | Kotlin, Jetpack Compose y Navigation Compose |
| Estado y arquitectura | MVVM, StateFlow y corrutinas |
| Datos locales | Room sobre SQLite |
| API | Retrofit y OkHttp |
| Recursos del dispositivo | Notificaciones, Storage Access Framework y PdfDocument |
| Segundo plano | WorkManager |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA e Hibernate |
| Base del servidor | MariaDB, con conector MySQL |
| Versionado | Git y GitHub |

El formulario usa `MovimientoFormularioUiState` para agrupar los campos y `MovimientoErrores` para agrupar los errores. El formulario y la confirmación observan la misma instancia de `MovimientoViewModel`, asociada a la entrada de navegación del formulario.

## Estructura del repositorio

```text
README.md
app/MonitoreoSilo/       Proyecto Android
backend/monitoreosilo/   Proyecto Spring Boot
backend/sql/            Scripts de apoyo para la base de datos
```

| Paquete Android | Responsabilidad |
| --- | --- |
| `model` | Entidades y enumeraciones |
| `data` | Room, DAO, conversores y migración |
| `network` | Retrofit, API, DTO y credencial local |
| `repository` | Datos locales y remotos |
| `ui/viewmodel` | Estado y lógica de presentación |
| `ui/screen` | Pantallas, componentes y generador PDF |
| `ui/navigation` | Rutas y navegación |
| `ui/theme` | Colores, tipografía y formas |
| `notificaciones` | Gestor, Worker y programación de avisos |

En el backend, `controller` expone la API, `service` aplica las reglas de movimientos, `repository` accede a la base, `model` representa los datos y `seguridad` gestiona credenciales y autorización.

## Preparación y ejecución

Se requiere Android Studio con el SDK del proyecto, JDK 21, Maven o su integración en IntelliJ, MariaDB y un emulador o dispositivo Android compatible. Para abrir reportes se necesita una aplicación que lea PDF.

### 1. Base de datos

Crear la base de desarrollo:

```sql
CREATE DATABASE IF NOT EXISTS monitoreo_silo_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Ajustar `backend/monitoreosilo/src/main/resources/application.properties` a la instalación local. Ejemplo:

```properties
spring.application.name=monitoreosilo
spring.datasource.url=jdbc:mysql://localhost:3306/monitoreo_silo_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MariaDBDialect
server.port=8080
```

Estas credenciales son solo un ejemplo local. No publicar contraseñas reales.

Si una base existente carece de `nivel_anterior` y `nivel_posterior`, revisar y ejecutar una sola vez el script `02_agregar_niveles_movimientos.sql` incluido en `backend/sql`. Omitirlo si las columnas ya existen. Respaldar la base antes de cambios de estructura.

Room utiliza la migración de versión 1 a 2 para conservar los datos locales y añadir ambos niveles como campos opcionales. Los movimientos antiguos pueden no tenerlos; la interfaz lo indica.

### 2. Backend

1. Iniciar MariaDB.
2. Abrir `backend/monitoreosilo` como proyecto Maven en IntelliJ.
3. Recargar las dependencias, incluida Spring Security.
4. Ejecutar `MonitoreosiloApplication` y comprobar el inicio en el puerto 8080.
5. Verificar que existan usuarios, granjas y silos de demostración.

El inicializador de demostración omite la carga cuando ya encuentra granjas. `ddl-auto=update` no garantiza que se carguen datos ficticios ni que toda actualización de una base antigua sea compatible.

### 3. Android en emulador

1. Abrir `app/MonitoreoSilo` en Android Studio y sincronizar Gradle.
2. Configurar en `RetrofitClient.kt`:

```kotlin
private const val BASE_URL = "http://10.0.2.2:8080/api/"
```

3. Seleccionar el emulador y ejecutar con Run.

### 4. Android en celular mediante USB

1. Activar las opciones de desarrollador y Depuración USB.
2. Conectar un cable de datos, desbloquear el teléfono y aceptar la autorización de depuración.
3. Seleccionar el celular en Android Studio.
4. Con el backend iniciado, ejecutar en PowerShell:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -d reverse tcp:8080 tcp:8080
```

El comando supone la ubicación habitual del SDK en Windows. Si es distinta, usar la ruta configurada en Android Studio. `-d` selecciona el dispositivo físico conectado por USB.

5. Configurar la URL y volver a instalar con Run:

```kotlin
private const val BASE_URL = "http://127.0.0.1:8080/api/"
```

6. Mantener el cable conectado. Repetir la redirección si se pierde después de desconectar o reiniciar.

La configuración `network_security_config.xml` permite HTTP local para `127.0.0.1`, `localhost` y `10.0.2.2`. `AndroidManifest.xml` referencia ese archivo mediante `android:networkSecurityConfig`. Cada dirección debe declararse una sola vez.

Para verificar la conexión, abrir en el navegador del celular `http://127.0.0.1:8080/api/silos`. Una respuesta 401 con el mensaje de inicio de sesión confirma que se alcanzó la API: el navegador no tiene una credencial Bearer.

La URL del emulador y la del celular son distintas. Mantener `/api/` y la barra final. El HTTP local es para pruebas académicas; un despliegue real requiere HTTPS.

### 5. Usuarios de demostración

Deben existir en la base local:

| Rol | RUT | Contraseña ficticia |
| --- | --- | --- |
| Operario | `11111111-1` | `1234` |
| Supervisor | `22222222-2` | `1234` |
| Jefatura | `33333333-3` | `1234` |

## Estados y alertas

| Porcentaje disponible | Estado |
| --- | --- |
| Menor a 20 % | Crítico |
| Desde 20 % y menor a 40 % | Advertencia |
| Desde 40 % | Normal |

El backend crea una alerta al cambiar el estado. Continuar disminuyendo un silo que ya está crítico no genera otra alerta por ese mismo estado. La recuperación a normal también genera un aviso. Marcar una alerta como leída no la elimina ni modifica el nivel del silo.

El registro actualiza nivel, fecha, movimiento y alerta correspondiente dentro de la transacción del servidor, utilizando el bloqueo del silo para su actualización.

## Notificaciones

- Se solicita una revisión al configurar sesión o granja y después de un movimiento exitoso.
- Existe una revisión periódica de 15 minutos; Android puede retrasarla.
- El Worker considera la última alerta de cada silo, sin leer y coincidente con su estado actual.
- El gestor evita volver a publicar una alerta ya notificada.
- Se requieren permiso, canal habilitado, acceso al backend y credencial vigente.
- Al tocar el aviso se abre el detalle del silo.
- Cerrar sesión invalida la configuración y solicita cancelar los trabajos.

Son notificaciones locales, no push. No se garantiza entrega instantánea ni se implementaron recordatorios repetidos. Desactivar las notificaciones no impide consultar las alertas dentro de la app.

## Sesión y consulta local

El backend emite credenciales opacas con duración de 24 horas, conservadas en memoria. Reiniciar el backend invalida las credenciales anteriores. Android almacena la credencial cifrada con AndroidKeyStore y el ID del usuario; no guarda la contraseña de login.

Android también comprueba un límite local de 24 horas mediante el reloj del teléfono. Un rechazo 401 o un vencimiento detectado cierra la sesión y vuelve al login. Los datos permanecen en Room, pero las pantallas requieren iniciar sesión otra vez. La comprobación local no reemplaza la validación del servidor.

Durante una sesión vigente se pueden consultar datos previamente guardados aunque el backend esté detenido. Iniciar una sesión nueva, marcar alertas como leídas y registrar movimientos requieren acceso al servidor. No existe una cola de movimientos offline.

Cerrar sesión elimina la credencial local e intenta revocarla remotamente. Si no hay conexión, el cierre local se completa, pero la revocación del servidor no puede confirmarse y la credencial remota permanece hasta su vencimiento.

Las contraseñas del servidor utilizan BCrypt para nuevos hashes y conservan compatibilidad con los hashes antiguos, actualizándolos después de un login exitoso cuando corresponde.

La última sincronización mostrada en Silos y Detalle corresponde a una actualización completa exitosa del ViewModel actual. No se guarda permanentemente ni indica que el nivel haya cambiado. La fecha de actualización del nivel es un dato independiente del silo.

## Reportes PDF

Como Jefatura: abrir Resumen, elegir granja y todos sus silos o uno específico, actualizar, entrar en Reportes y guardar el documento en la ubicación elegida.

El PDF contiene:

- Granja, selección y fecha de generación.
- Alimento disponible, capacidad y ocupación de los silos incluidos.
- Total de silos y cantidades en crítico, advertencia y normal.
- Tabla por silo con código, alimento, capacidad, porcentaje, estado y última actualización.
- Silos ordenados por urgencia: crítico, advertencia y normal.
- Orientación de reposición según sus estados.
- Totales de cargas, descargas y consumo de los últimos siete días, con intervalo y cantidad de movimientos.
- Nota sobre la fuente local y numeración de páginas.

El generador contempla salto de página y repetición del encabezado de tabla. Su funcionamiento con varias páginas sigue pendiente de prueba.

El documento no exporta cada movimiento individual del historial. Los datos pueden estar desactualizados o incompletos si falta sincronizar. Abrir último reporte requiere una aplicación compatible; no existe un catálogo permanente de archivos dentro de la app.

## Recursos nativos y diseño

Se integran notificaciones y el selector de documentos para guardar PDF, además de apertura mediante una aplicación externa y calendario nativo para las fechas del historial.

La interfaz utiliza Material 3, azul como color principal, indicadores de estado con texto y color, imágenes ilustrativas de silos, animación del nivel, indicadores de carga y avisos de resultado. Las imágenes incorporadas para Inicio y Login fueron generadas como recursos ilustrativos; no corresponden a una granja real del proyecto.

## Pruebas manuales

Pruebas realizadas en un dispositivo Android físico el **14 de octubre de 2026**, ejecutadas y confirmadas. Son pruebas manuales; no constituyen una suite automatizada ni una auditoría de seguridad.

| N.º | Flujo | Resultado informado |
| --- | --- | --- |
| 1 | Campos vacíos, login de Operario y cierre/reingreso sin bloqueo | Aprobado |
| 2 | Cantidad inválida, confirmación, volver a editar y movimiento válido con niveles e historial | Aprobado |
| 3 | Retiro superior a existencias y carga superior a capacidad, sin cambios de datos | Aprobado |
| 4 | Transiciones a advertencia, crítico y normal, alertas y apertura desde notificación | Aprobado |
| 5 | Comportamiento de Operario, Supervisor y Jefatura en la interfaz | Aprobado |
| 6 | PDF por granja y silo, apertura, contenido y cancelación del guardado | Aprobado |
| 7 | Consulta local y restauración de sesión vigente con backend detenido | Aprobado |
| 8 | Reinicio del backend, rechazo de credencial, regreso al login y nuevo acceso | Aprobado |
| 9 | Búsqueda, filtros de silos y alertas, fechas y tipo de historial | Aprobado |
| 10 | Orientación, texto grande, teclado, menú y botón Atrás | Aprobado |
| 11 | Notificaciones desactivadas y reactivadas, con alerta interna disponible | Aprobado |
| 12 | Cierre de sesión, reapertura en login y bloqueo del regreso a datos | Aprobado |

### Comprobaciones pendientes

- Permisos mediante llamadas directas a la API, incluyendo acceso a otra granja e identificación de otro usuario.
- Vencimiento local de 24 horas sin conexión; el rechazo tras reiniciar el backend sí fue probado.
- PDF con suficientes silos o textos largos para ocupar varias páginas.
- Prueba específica de primera solicitud de permiso de notificaciones rechazada.
- Cancelación y concurrencia de Workers al cerrar sesión, más allá de comprobar el cierre de la interfaz.
- Restauración tras terminación forzada del proceso y comprobación del formulario tras recreación del proceso. Quitar la app de recientes no demuestra todos esos casos.
- Pruebas en otros tamaños de pantalla y versiones de Android.


