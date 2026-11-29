# Monitoreo de Silos

Aplicación Android para consultar el alimento disponible por granja y silo, registrar cargas, descargas y consumos, revisar históricos y recibir avisos de cambios de estado. Apoya la consulta en terreno y la planificación de reposiciones.

Proyecto académico de **Desarrollo de Aplicaciones Móviles — DSY1105**, basado en el caso **Monitoreo de alimento en silos**. Utiliza exclusivamente datos ficticios de demostración.

## Autora

**Jael Reyes**. 

## Datos del proyecto

Se utilizan las granjas Melipilla, Rancagua y Talca, con cuatro silos por granja. Los datos son ficticios y permiten probar niveles, movimientos, alertas y reposiciones.

El cargador inicial agrega los datos que faltan sin borrar los registros existentes ni reiniciar el alimento disponible. Si la base contiene otros silos, también se conservan. La carga inicial se puede desactivar con `app.demo.enabled=false`.

## Funcionalidades

- Inicio de sesión con RUT y contraseña, validaciones por campo y opción de mostrar u ocultar la contraseña.
- Ayuda de acceso mediante “¿Olvidaste tu contraseña?”. Informa cómo contactar al administrador; no restablece contraseñas ni envía solicitudes.
- Autenticación de la API mediante credenciales Bearer y permisos por rol y granja en el backend.
- Restauración de sesión vigente sin guardar la contraseña del usuario en el teléfono.
- Cierre automático y regreso al login cuando el servidor rechaza la credencial o vence el límite local de sesión.
- Inicio y navegación según el rol, con barra inferior en vertical y menú lateral accesible mediante ☰. En horizontal se utiliza una barra superior compacta, sin panel fijo ni barra inferior.
- Selección de granja en Silos y Alertas para Supervisor y Jefatura. Operario consulta su granja asignada.
- Búsqueda de silos por código y filtros Todos, Crítico, Advertencia y Normal.
- Consulta de capacidad, alimento disponible, porcentaje, tipo de alimento, estado y última actualización del silo.
- Estimación de consumo diario y días disponibles con siete días completos de consumos; sin datos suficientes no se calcula una proyección.
- Incidencias reportadas por operarios y supervisores, con respuesta y resolución del supervisor.
- Reposiciones programadas por supervisor, con cantidad esperada, fecha de llegada y seguimiento de kilos recibidos y pendientes. Operario registra las recepciones mediante cargas vinculadas; se permiten entregas parciales.
- Registro de movimientos por operario, con observaciones opcionales y validación de cantidad, capacidad y existencias.
- Formulario y pantalla de confirmación que comparten el mismo ViewModel. Volver a editar conserva los datos.
- Confirmación de éxito al volver al detalle del silo.
- Historial de niveles calculados después de movimientos y registro de movimientos con niveles anterior y posterior, ordenado desde el más reciente, con filtros combinados por tipo y fechas.
- Alertas de advertencia, nivel crítico y recuperación a normal; filtros Todas, Pendientes y Leídas, y marcado como leídas por operario o supervisor. Jefatura consulta sin modificarlas.
- Actualización de Alertas al entrar y cada 30 segundos mientras la pantalla está activa.
- Notificaciones locales mediante WorkManager, con apertura del detalle del silo.
- Resumen por granja o silo: alimento disponible, capacidad, estados y movimientos de los últimos siete días.
- Vista previa del contenido del reporte con la granja, los silos y las cantidades seleccionadas; exportación y apertura de PDF mediante los recursos de Android.
- Persistencia local con Room y consulta de datos guardados cuando el backend no está disponible, durante una sesión vigente.
- Carga en verde, descarga en ámbar y consumo en violeta, con etiquetas e iconos en formularios, historiales y resumen; los totales del PDF conservan los colores.
- Tarjetas de consumo y duración estimada; cuando faltan registros se muestra “Estimación pendiente”.
- Distribuciones adaptables, controles desplazables y ajustes para texto grande.

- Administración de silos por Jefatura: creación, consulta, edición y eliminación de silos sin historial, con validaciones en el backend.
- Consulta del clima actual de Melipilla mediante Open-Meteo: temperatura, humedad, viento y condición meteorológica, con actualización manual.

## Roles y permisos

|     Rol    |             Consulta                                 |    Registro de movimientos   |           Reportes              |
|     ---    |              ---                                     |              ---             |             ---                 |
|   Operario |     Su granja, silos, alertas e historial            |        En su granja          |        Sin acceso a Resumen     |
|  Supervisor|    Distintas granjas, silos, alertas e historial     |        No permitido          |        Sin acceso a Resumen     |
|   Jefatura |    Distintas granjas, silos, alertas e historial     |     No permitido             | Resumen y PDF por granja o silo |

Operario registra movimientos únicamente en su granja. Supervisor coordina reposiciones, reporta/resuelve incidencias y revisa alertas; no registra movimientos. Jefatura consulta y exporta reportes y administra silos, sin modificar movimientos, seguimientos ni lectura de alertas.

La selección realizada en Silos y Alertas se comparte con la granja activa de navegación y las revisiones de notificaciones. La selección dentro de Resumen es independiente.

El backend comprueba los permisos; ocultar botones en Android no sustituye esa autorización. El usuario de un movimiento debe corresponder a la credencial autenticada.

Jefatura dispone de una interfaz de administración de silos. No se implementó administración de granjas ni usuarios. La creación y edición validan capacidad y nivel; la eliminación está restringida a silos sin historial.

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
| API externa | Open-Meteo, Retrofit y Gson |
| Pruebas unitarias | Kotest, JUnit 5, MockK y kotlinx-coroutines-test |
| Pruebas instrumentadas | AndroidX JUnit 4 y Compose UI Test |
| Cobertura | JaCoCo |

El formulario usa `MovimientoFormularioUiState` para agrupar los campos y `MovimientoErrores` para agrupar los errores. El formulario y la confirmación observan la misma instancia de `MovimientoViewModel`, asociada a la entrada de navegación del formulario.

## Estructura del repositorio

```text
README.md
backend/monitoreosilo/docs/PRUEBAS_MONITOREOSILO.md       Documentación de pruebas      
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
spring.jpa.properties.hibernate.dialect=org.hibernate.community.dialect.MariaDBLegacyDialect
spring.jpa.open-in-view=false
spring.autoconfigure.exclude=org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration
server.port=8080
```

La configuración corresponde al entorno local con MariaDB 10.4. El dialecto `MariaDBLegacyDialect` requiere la dependencia `org.hibernate.orm:hibernate-community-dialects` en el `pom.xml` del backend. Las credenciales del ejemplo deben ajustarse a la instalación local.

Si una base existente carece de `nivel_anterior` y `nivel_posterior`, revisar y ejecutar una sola vez el script `02_agregar_niveles_movimientos.sql` incluido en `backend/sql`. Omitirlo si las columnas ya existen. Respaldar la base antes de cambios de estructura.

Room está en la versión 4 y conserva las migraciones:

- 1→2: niveles anterior y posterior de movimientos.
- 2→3: tipo de alimento, observaciones, vínculo de reposición y seguimientos.
- 3→4: cantidades programada y recibida de las reposiciones.

En el servidor, si faltan las columnas de cantidades, ejecutar `backend/sql/04_cantidades_reposiciones.sql` con la base del proyecto seleccionada y reiniciar el backend actualizado. Los registros antiguos sin cantidad no se completan con valores inventados; se identifican en la interfaz.

### 2. Backend

1. Iniciar MariaDB.
2. Abrir `backend/monitoreosilo` como proyecto Maven en IntelliJ.
3. Recargar las dependencias, incluida Spring Security.
4. Ejecutar `MonitoreosiloApplication` y comprobar el inicio en el puerto 8080.
5. Verificar que existan usuarios, granjas y silos de demostración.

El inicializador de demostración completa por nombre y código los datos que faltan sin vaciar las tablas ni reiniciar niveles existentes. Hibernate actualiza el esquema mediante `ddl-auto=update`; respalda antes de actualizar una base antigua. El cargador se puede desactivar con `app.demo.enabled=false`.

### 3. Android en emulador o celular por USB

1. Abrir `app/MonitoreoSilo` en Android Studio y sincronizar Gradle.
2. Mantener MariaDB y el backend iniciados.
3. Seleccionar el emulador o conectar el celular con un cable de datos. En el celular, activar Depuración USB y aceptar la autorización.
4. Pulsar **Run**.

La dirección del backend se configura en `RetrofitClient.kt`. Para un backend local, `10.0.2.2` permite acceder al equipo anfitrión desde el emulador Android; si la configuración utiliza `127.0.0.1`, se requiere redirección mediante ADB:

```bash
adb reverse tcp:8080 tcp:8080
```

La tarea `:app:prepararConexionBackend` está asociada a la compilación debug. Para un APK instalado directamente, comprobar la dirección configurada y preparar la redirección manualmente si corresponde. En un dispositivo físico, `10.0.2.2` no representa al equipo anfitrión. Mantener el backend activo durante las pruebas.

La configuración `network_security_config.xml` permite la conexión HTTP local utilizada en el proyecto. Una respuesta 401 al abrir un endpoint protegido en el navegador confirma que la API responde, pero no significa que exista una sesión iniciada en ese navegador.

### 4. Usuarios de demostración

Deben existir en la base local:

| Rol | RUT | Contraseña ficticia |
| --- | --- | --- |
| Operario de Melipilla | `11111111-1` | `1234` |
| Operario de Rancagua | `44444444-4` | `1234` |
| Operario de Talca | `55555555-5` | `1234` |
| Supervisor | `22222222-2` | `1234` |
| Jefatura | `33333333-3` | `1234` |

Estas son las contraseñas ficticias del cargador inicial. Si los usuarios ya existían con otra contraseña, sus datos se conservan.

## Estados y alertas

| Porcentaje disponible | Estado |
| --- | --- |
| Menor a 20 % | Crítico |
| Desde 20 % hasta 30 %, ambos incluidos | Advertencia |
| Mayor a 30 % | Normal |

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
- Tipo de alimento, consumo diario estimado y duración por silo, indicando cuando no hay datos suficientes.
- Orientación de reposición según sus estados.
- Totales de cargas, descargas y consumo de los últimos siete días, con intervalo y cantidad de movimientos.
- Nota sobre la fuente local y numeración de páginas.

El generador contempla salto de página y repetición del encabezado de tabla. Su funcionamiento con varias páginas sigue pendiente de prueba.

El documento no exporta cada movimiento individual del historial. Los datos pueden estar desactualizados o incompletos si falta sincronizar. Abrir último reporte requiere una aplicación compatible; no existe un catálogo permanente de archivos dentro de la app.

## Recursos nativos y diseño

Se integran notificaciones y el selector de documentos para guardar PDF, además de apertura mediante una aplicación externa y calendario nativo para las fechas del historial.

La interfaz utiliza  azul como color principal, indicadores de estado con texto y color, imágenes ilustrativas de silos, animación del nivel, indicadores de carga y avisos de resultado. Los movimientos se diferencian con verde para carga, ámbar para descarga y violeta para consumo. Problemas y reposiciones muestran el estado, la granja y el silo, con las soluciones y cantidades separadas de las acciones. Las imágenes incorporadas para Inicio y Login fueron generadas como recursos ilustrativos; no corresponden a una granja real del proyecto.

## Pruebas manuales

Pruebas realizadas en un dispositivo Android físico el **14 de octubre de 2026**. Corresponden a una versión anterior; las pruebas del 20 de octubre se registran al final. Son pruebas manuales y no constituyen una auditoría de seguridad.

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


## Consumo, niveles y seguimiento

- Consumo diario estimado: suma de movimientos `CONSUMO` en los siete días calendario completos anteriores al corte / 7. Se exige al menos un consumo válido en cada día; se excluyen cargas, descargas, fechas futuras y otros silos. No se supone que un día sin registro equivale a consumo cero.
- Disponibilidad estimada: nivel actual / consumo diario estimado. Depende de los registros y no garantiza una fecha de agotamiento. En consulta sin conexión usa los datos locales y el corte del teléfono; sincronizar no convierte la proyección en una medición de sensores.
- Historial de niveles: valores posteriores calculados por el servidor al registrar movimientos. Los históricos antiguos sin niveles permanecen disponibles en Movimientos, pero no se inventan mediciones para ellos.
- Incidencias: `PENDIENTE → RESUELTA`, con respuesta obligatoria del supervisor.
- Reposiciones: supervisor indica cantidad y fecha prevista. Programarlas no modifica el alimento del silo. Operario registra la cantidad que llegó mediante una carga vinculada del mismo silo.
- Recepción parcial: la entrega sigue `PROGRAMADA` mientras existan kilos pendientes y se muestra como “Recepción parcial”. Al recibir toda la cantidad pasa a `COMPLETADA`. No se permite recibir más de lo pendiente ni superar la capacidad del silo.
- Cada carga conserva el vínculo de reposición; el seguimiento guarda la última carga vinculada y acumula la cantidad recibida. Supervisor puede cancelar una entrega en curso con un motivo. Si ya hubo recepciones parciales, esos movimientos y el alimento recibido se conservan.
- Recibir una reposición no implica que el silo haya quedado lleno o normal. El estado se calcula con el nivel resultante. Ante una respuesta de red incierta al guardar, se debe revisar el historial antes de repetir el registro.
- Marcar una alerta como leída no resuelve una incidencia ni completa una reposición. La lectura es compartida, no individual por usuario.

## Pruebas de la actualización del 20 de octubre de 2026

Pruebas manuales realizadas en el celular y confirmadas durante la revisión de la app:

| Flujo | Resultado |
| --- | --- |
| Programar una reposición de 1.000 kg y consultar cantidad recibida y pendiente | Aprobado |
| Recibir 400 kg, mantener la entrega parcial y completar con 600 kg | Aprobado |
| Validar el límite pendiente antes de completar la entrega | Aprobado |
| Reportar un problema como operario, resolverlo como supervisor y consultar la solución desde ambos perfiles | Aprobado |
| Consultar el seguimiento como jefatura sin acciones de modificación | Aprobado |
| Cancelar una entrega de 500 kg, consultar el motivo y comprobar que no permita recepción ni cambie el alimento | Aprobado |
| Registrar carga de 10 kg, descarga de 5 kg y consumo de 2 kg; verificar diferencia final de +3 kg e historiales | Aprobado |
| Diferenciar movimientos por colores y etiquetas, y utilizar los filtros por tipo | Aprobado |
| Revisar el diseño de Resumen, las estimaciones y la selección de granja y silo | Aprobado |
| Guardar un PDF nuevo, comprobar la selección y abrir el último reporte | Aprobado |
| Revisar el desplazamiento y la presentación en horizontal en las pantallas probadas | Aprobado |

Estas comprobaciones se suman a las pruebas anteriores. 



## API REST del microservicio

El backend Spring Boot utiliza el puerto 8080 y el prefijo `/api`. Salvo el login, las operaciones requieren una credencial Bearer válida y los permisos correspondientes.

| Módulo | Método | Endpoint | Descripción | Acceso / permiso |
|---|---|---|---|---|
| Autenticación | POST | `/api/auth/login` | Iniciar sesión y obtener token | Público |
| Autenticación | POST | `/api/auth/logout` | Revocar sesión | Autenticado |
| Granjas | GET | `/api/granjas` | Listar granjas visibles | Autenticado, filtrado por granja/rol |
| Granjas | GET | `/api/granjas/{id}` | Consultar granja | Acceso a la granja |
| Silos | GET | `/api/silos` | Listar silos visibles | Autenticado, filtrado por granja/rol |
| Silos | GET | `/api/silos/{id}` | Consultar silo | Acceso a la granja del silo |
| Silos | GET | `/api/silos/granja/{idGranja}` | Silos de una granja | Acceso a la granja |
| Silos | POST | `/api/silos` | Crear silo | Solo JEFATURA |
| Silos | PUT | `/api/silos/{id}` | Editar silo | Solo JEFATURA |
| Silos | DELETE | `/api/silos/{id}` | Eliminar silo sin historial | Solo JEFATURA |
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

**Total: 21 endpoints** (18 originales + 3 nuevos del CRUD de silos).

La documentación detallada se encuentra en [ENDPOINTS_MONITOREOSILO.md](backend/monitoreosilo/docs/ENDPOINTS_MONITOREOSILO.md). El CRUD de silos se integra desde Android mediante Retrofit, Repository y ViewModel. El backend valida las reglas de negocio y conserva el historial.

## API externa: Open-Meteo

La pantalla Inicio incorpora el clima actual de Melipilla como referencia meteorológica de demostración. No representa mediciones de sensores del silo ni la ubicación GPS del usuario.

- URL base: `https://api.open-meteo.com/`.
- Método: `GET /v1/forecast`.
- Parámetros: `latitude`, `longitude` y `current`.
- Variables: `temperature_2m`, `relative_humidity_2m`, `wind_speed_10m` y `weather_code`.
- Flujo: `ClimaApiService` → `ClimaRepository` → `ClimaViewModel` → pantalla Inicio.
- Cliente independiente: `ClimaRetrofitClient`, sin enviar las credenciales del microservicio propio.
- La interfaz presenta carga, resultado, error y actualización manual.

Fuente: [Open-Meteo](https://open-meteo.com/). Requiere acceso a Internet.

## Pruebas automatizadas — 29 de noviembre de 2026

| Indicador | Resultado |
| --- | ---: |
| Pruebas unitarias aprobadas | 424 / 424 |
| Pruebas instrumentadas aprobadas | 9 / 9 |
| Cobertura de líneas de Repository | 96,85 % |
| Cobertura de líneas de ViewModel | 97,83 % |
| Cobertura conjunta de líneas | **97,60 %** |

Se utilizaron Kotest, JUnit, MockK, kotlinx-coroutines-test, Compose UI Test y JaCoCo. Ambas capas lógicas superan el mínimo académico del 80 %. La cobertura indicada no corresponde a toda la aplicación. Las pruebas instrumentadas se completaron en Android 15 (API 35).

El detalle de los casos, metodología, cobertura, corrección de defectos, comandos de ejecución, informes locales y limitaciones se encuentra en [Documentación de pruebas de MonitoreoSilo](backend/monitoreosilo/docs/PRUEBAS_MONITOREOSILO.md).

## APK firmado — versión release

El 29 de noviembre de 2026 se generó el APK firmado mediante Android Studio, seleccionando la variante `release` y un almacén de claves `.jks` con alias `monitoreosilo`.

- Archivo generado: `app/MonitoreoSilo/app/release/app-release.apk`.
- Nombre del archivo de entrega: `MonitoreoSilo.apk`.
- Firma verificada con `apksigner`: esquema v2 válido, un firmante RSA de 2048 bits.
- Instalación manual del APK en un emulador independiente Android 15 (API 35), sin utilizar Run.
- Funcionamiento, conexión al backend y notificaciones de silo crítico confirmados durante la revisión manual.

Para reproducir la generación, usar **Build > Generate Signed Bundle / APK**, seleccionar APK, configurar el almacén de claves y elegir release. Para verificar el archivo, ejecutar `apksigner verify --verbose --print-certs MonitoreoSilo.apk` desde las herramientas de compilación del SDK o con su ruta completa.

El APK requiere el backend disponible para iniciar sesión y efectuar operaciones remotas. Las notificaciones requieren autorización de Android. El almacén de claves y sus contraseñas deben mantenerse protegidos y entregarse únicamente por el canal académico autorizado; no publicar contraseñas ni claves privadas en GitHub.

## Control de versiones

El control de versiones se realiza con Git y GitHub. 
