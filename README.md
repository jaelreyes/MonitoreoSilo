# Monitoreo de Silos

Aplicación Android para consultar el alimento disponible por granja y silo, registrar cargas, descargas y consumos, revisar movimientos y recibir avisos de cambios de estado.

Proyecto académico de Desarrollo de Aplicaciones Móviles, DSY1105, basado en el caso Monitoreo de alimento en silos.

## Autora

**Jael Reyes**

## Funcionalidades

- Inicio de sesión con RUT y contraseña.
- Validación de campos y mensajes de error.
- Accesos según el rol del usuario.
- Restauración de la sesión local sin guardar la contraseña.
- Consulta de capacidad, alimento disponible, porcentaje, estado y fecha de actualización de los silos.
- Registro de cargas, descargas y consumos con validación de cantidad, capacidad y existencias.
- Detalle del silo separado en las pestañas Nivel e Historial.
- Historial de movimientos ordenado desde el más reciente.
- Filtro del historial por fechas Desde y Hasta, con calendario y opción para limpiar el filtro.
- Alertas por advertencia, nivel crítico y recuperación a normal.
- Filtros de alertas: Todas, Pendientes y Leídas.
- Marcado de alertas como leídas.
- Actualización de alertas al entrar y cada 30 segundos mientras la pantalla está activa.
- Notificaciones locales con apertura del detalle del silo al tocar el aviso.
- Resumen de existencias y movimientos de los últimos siete días.
- Selección de granja y silo para consultar resúmenes y generar reportes.
- Pantalla separada en las pestañas Resumen y Reportes.
- Exportación de reportes PDF mediante el selector de documentos de Android.
- Apertura del último reporte con una aplicación compatible.
- Consulta de datos previamente guardados mediante Room cuando el backend no está disponible.
- Interfaz azul con pantallas y tarjetas compactas.
- Registro del nivel de alimento antes y después de cada movimiento nuevo.
- Migración de Room de versión 1 a 2, conservando los datos existentes.

## Roles

| Rol | Funciones principales |
| --- | --- |
| Operario | Consultar su granja y registrar movimientos. |
| Supervisor | Seleccionar distintas granjas y consultar sus silos y alertas. |
| Jefatura | Consultar resúmenes y exportar reportes de distintas granjas y silos. |

La selección de granja para reportes es independiente de la granja usada por las notificaciones.

La navegación por rol no sustituye la autorización de los endpoints en el backend.

## Tecnologías y arquitectura

- Android: Kotlin, Jetpack Compose, Material 3 y Navigation Compose.
- Arquitectura MVVM: modelos, repositorios, ViewModels y pantallas.
- Estado reactivo con StateFlow y corrutinas.
- Persistencia local con Room.
- Consumo de API con Retrofit y OkHttp.
- Trabajo en segundo plano con WorkManager.
- Notificaciones de Android.
- Guardado de documentos con Storage Access Framework.
- Generación de PDF con PdfDocument de Android.
- Backend: Java, Spring Boot, Spring Data JPA e Hibernate.
- Base de datos MariaDB.
- Control de versiones con Git y GitHub.

## Estructura del repositorio

```text
README.md
app/MonitoreoSilo/       Proyecto Android
backend/monitoreosilo/   Proyecto Spring Boot
```

Organización del proyecto Android:

| Paquete | Contenido |
| --- | --- |
| `model` | Entidades y enumeraciones. |
| `data` | Base de datos Room y DAO. |
| `network` | Cliente Retrofit, servicio API y DTO. |
| `repository` | Acceso a datos locales y remotos. |
| `ui/viewmodel` | Estado y lógica de presentación. |
| `ui/screen` | Pantallas y generación del reporte PDF. |
| `ui/navigation` | Rutas y navegación por rol. |
| `ui/theme` | Colores, tipografía y formas. |
| `notificaciones` | Publicación y programación de avisos. |

## Preparación del entorno

Se requiere:

- Git.
- Android Studio con el SDK del proyecto.
- Un emulador o celular Android.
- Un JDK compatible con el `pom.xml` del backend.
- MariaDB en ejecución.
- Una aplicación compatible para abrir los PDF exportados.

Si se utiliza una base existente sin las columnas nivel_anterior y
nivel_posterior, ejecutar una sola vez el archivo
backend/monitoreosilo/sql/02_agregar_niveles_movimientos.sql.
Si ambas columnas ya existen, omitir este paso.


### 1. Descargar el proyecto

Clonar el repositorio desde su URL en GitHub.

La raíz del proyecto contiene las carpetas `app` y `backend`.

### 2. Configurar la base de datos

Crear una base llamada `monitoreo_silo_db`, por ejemplo desde phpMyAdmin:

```sql
CREATE DATABASE IF NOT EXISTS monitoreo_silo_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Revisar:

```text
backend/monitoreosilo/src/main/resources/application.properties
```

Ajustar la URL, el usuario y la contraseña a la instalación local:

```properties
spring.application.name=monitoreosilo

spring.datasource.url=jdbc:mysql://localhost:3306/monitoreo_silo_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MariaDBDialect

server.port=8080
```

La configuración utiliza el conector MySQL con un servidor MariaDB y el dialecto MariaDB.

`ddl-auto=update` crea o actualiza las tablas según las entidades, pero no carga por sí solo los datos de demostración.

No publicar contraseñas reales en el repositorio.

### 3. Ejecutar el backend

1. Abrir `backend/monitoreosilo` en IntelliJ IDEA como proyecto Maven.
2. Esperar la resolución de dependencias.
3. Ejecutar `MonitoreosiloApplication`.
4. Verificar en la consola que el servidor inició en el puerto 8080.
5. Comprobar que existan los datos de demostración.

El inicializador Demo omite la carga cuando ya encuentra granjas. Si faltan usuarios o silos en una base existente, revisar sus datos antes de realizar cambios.

### 4. Ejecutar Android

1. Abrir `app/MonitoreoSilo` en Android Studio.
2. Sincronizar Gradle.
3. Revisar la URL base en `RetrofitClient`.
4. Seleccionar el módulo `app` y el dispositivo.
5. Ejecutar la aplicación.

Para acceder al backend del computador desde el emulador:

```text
http://10.0.2.2:8080/
```

Para un celular físico, configurar la IP local del computador y el puerto 8080. Ambos equipos deben estar en una red que permita comunicarse.

Mantener la barra final en la URL base de Retrofit. Si no hay conexión, revisar que el backend esté iniciado y que el firewall permita el acceso al puerto.

### 5. Usuarios de demostración

Estas credenciales corresponden a los datos ficticios utilizados durante el desarrollo. Deben existir en la base de datos local.

| Rol | RUT | Contraseña de prueba |
| --- | --- | --- |
| Operario | `11111111-1` | `1234` |
| Supervisor | `22222222-2` | `1234` |
| Jefatura | `33333333-3` | `1234` |

## Estados y alertas

| Porcentaje disponible | Estado |
| --- | --- |
| Menor a 20 % | CRÍTICO |
| Desde 20 % y menor a 40 % | ADVERTENCIA |
| Desde 40 % | NORMAL |

El backend crea una alerta cuando cambia el estado del silo.

Continuar disminuyendo un silo que ya está crítico no genera otra alerta por ese mismo estado. La recuperación a NORMAL también genera un aviso.

La pantalla permite consultar todas las alertas, solo las pendientes o solo las leídas. Marcar una alerta como leída no la elimina.

## Notificaciones

Las notificaciones son locales y se publican después de revisar los datos del backend.

- Se solicita una revisión al configurar una sesión o granja.
- Se solicita otra revisión después de registrar un movimiento exitoso.
- Existe una revisión periódica de 15 minutos mediante WorkManager.
- Android puede retrasar el trabajo periódico.
- Se requiere permiso de notificaciones y conexión con el backend.
- Al tocar el aviso, se abre el detalle del silo.
- No se implementaron recordatorios repetidos.

El Worker considera la alerta más reciente de cada silo y comprueba que esté sin leer y que coincida con el estado actual del silo.

El gestor evita publicar nuevamente una alerta ya notificada.

No son notificaciones push y su entrega instantánea no está garantizada.

## Uso sin conexión y sesión

Room conserva los silos, movimientos, alertas, granjas y usuarios sincronizados.

Si falla una actualización, se muestran los datos guardados y un aviso. Iniciar una sesión nueva y registrar movimientos requieren conexión con el backend.

No se implementó una cola de movimientos sin conexión.

La restauración local conserva el ID del usuario y recupera sus datos desde Room, sin almacenar su contraseña. Cerrar sesión elimina la referencia de sesión y cancela las revisiones de alertas.

## Reportes PDF

Para generar un reporte:

1. Iniciar sesión como Jefatura.
2. Abrir Resumen.
3. Seleccionar una granja.
4. Elegir todos los silos o uno específico.
5. Actualizar los datos si es necesario.
6. Entrar en la pestaña Reportes.
7. Pulsar Guardar reporte PDF.
8. Elegir la ubicación del documento.

El PDF incluye:

- Nombre de la granja.
- Selección incluida y fecha de generación.
- Cantidad de silos, alimento disponible, capacidad y ocupación.
- Cantidad de silos críticos y en advertencia.
- Código, capacidad, alimento disponible, porcentaje, estado y fecha de actualización de cada silo.
- Totales de cargas, descargas y consumo de los últimos siete días.
- Cantidad de movimientos del período.

El documento agrega páginas cuando el contenido lo requiere.

Los reportes se elaboran con los datos guardados en el teléfono. Los totales pueden estar incompletos si falta sincronizar.

El botón Abrir último reporte necesita una aplicación compatible instalada. No existe un catálogo permanente de reportes dentro de la app; los documentos quedan en la ubicación elegida al guardarlos.

## Recursos nativos

Se utilizan dos recursos nativos:

1. Notificaciones de Android, con permisos, canales y apertura de la aplicación.
2. Selector de documentos de Android para guardar reportes PDF.

También se utiliza una aplicación externa compatible para abrir el documento exportado.

## Diseño de las pantallas

- Inicio: saludo y accesos según el rol.
- Granjas: listado con nombre, ubicación y selección.
- Silos: tarjetas con código, estado, porcentaje y kilos disponibles.
- Detalle: pestañas Nivel e Historial.
- Alertas: filtros Todas, Pendientes y Leídas.
- Resumen: selección de granja y silo, con pestañas Resumen y Reportes.
- Registro: tipo de movimiento, cantidad y confirmación.
- Login: RUT, contraseña y validaciones por campo.

La interfaz utiliza azul como color principal, con colores diferenciados para advertencia y nivel crítico.

## Verificación del proyecto

Durante el desarrollo se comprobaron:

- Registro de movimientos y consulta del historial.
- Actualización automática de alertas.
- Recepción de notificaciones y apertura del detalle del silo.
- Avisos de recuperación a NORMAL.
- Selección de granja y silo para los reportes.
- Consulta de datos guardados con el backend apagado durante una sesión abierta.

La última versión incorpora el rediseño de las pantallas, la exportación PDF y el filtro de alertas leídas. Su funcionamiento fue reportado durante el desarrollo; queda pendiente la revisión completa en un celular físico.

### Pruebas pendientes en dispositivo físico

- Revisar distribución, tamaños, desplazamiento y teclado.
- Guardar y abrir PDF de un silo y de todos los silos.
- Comprobar el contenido y la paginación del PDF.
- Probar los filtros de alertas y el marcado como leídas.
- Comprobar la recepción de notificaciones y su navegación.
- Cerrar y abrir la aplicación para verificar la restauración de sesión.
- Abrir con el backend apagado y consultar los datos guardados.
- Cerrar sesión y comprobar que no se restaure al abrir nuevamente.
- Probar los tres roles y las validaciones de forma sistemática.
- Probar el permiso de notificaciones rechazado.
- Comprobar la cancelación de las revisiones al cerrar sesión.
- Revisar orientación horizontal y distintos tamaños de pantalla.