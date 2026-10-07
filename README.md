# Monitoreo de Silos

Aplicación Android para consultar alimento disponible por granja y silo, registrar cargas, descargas y consumos, revisar históricos y recibir avisos de cambios de estado. Proyecto académico de Desarrollo de Aplicaciones Móviles, DSY1105, basado en el caso Monitoreo de alimento en silos.

## Autora

**Jael Reyes**.  

## Funcionalidades

- Inicio de sesión con RUT y contraseña, validaciones por campo y acceso según rol.
- Consulta de capacidad, nivel disponible, porcentaje, estado y fecha de actualización de los silos.
- Registro de cargas, descargas y consumos con validación de cantidad, capacidad y existencias.
- Historial de movimientos por silo.
- Alertas de advertencia, nivel crítico y recuperación a normal; filtro de pendientes y marcado como leídas.
- Actualización de Alertas al entrar y cada 30 segundos mientras la pantalla está activa.
- Notificaciones locales mediante WorkManager, con apertura del silo al tocar el aviso.
- Resumen de existencias y movimientos de los últimos siete días.
- Selección de granja y silo en Resumen para Jefatura.
- Exportación CSV de todos los silos de una granja o de un silo específico mediante el selector de archivos de Android.
- Botón para abrir el último reporte con una aplicación compatible.
- Consulta de datos previamente guardados mediante Room cuando el backend no está disponible.
- Restauración de la sesión local implementada, pendiente de prueba completa en dispositivo físico.

## Roles

| Rol | Funciones principales |
| --- | --- |
| Operario | Consultar su granja y registrar movimientos. |
| Supervisor | Monitorear distintas granjas y consultar silos y alertas. |
| Jefatura | Consultar resúmenes y exportar reportes de distintas granjas y silos. |

La selección de granja para reportes es independiente de la granja usada por las notificaciones. La navegación por rol no sustituye la autorización de endpoints en el backend.

## Tecnologías y arquitectura

- Android: Kotlin, Jetpack Compose, Material 3 y Navigation Compose.
- Arquitectura MVVM: modelos, repositorios, ViewModels y pantallas.
- Estado reactivo con StateFlow y corrutinas.
- Persistencia local con Room.
- Consumo de API con Retrofit y OkHttp.
- Trabajo en segundo plano con WorkManager.
- Notificaciones de Android y almacenamiento mediante Storage Access Framework.
- Backend: Java, Spring Boot, Spring Data JPA e Hibernate.
- Base de datos MariaDB y control de versiones con Git y GitHub.

## Estructura del repositorio

```
  README.md
  app/MonitoreoSilo/       Proyecto Android
  backend/monitoreosilo/   Proyecto Spring Boot
```

En Android, `model` contiene las entidades; `data`, la base Room y los DAO; `network`, el cliente y los DTO; `repository`, el acceso a datos; `ui/viewmodel`, la lógica de presentación; `ui/screen`, las pantallas; `ui/navigation`, las rutas; y `notificaciones`, la publicación y programación de avisos.

## Preparación del entorno

Se requiere Git, Android Studio con el SDK del proyecto, un emulador o celular Android, un JDK compatible con el `pom.xml` del backend, y MariaDB en ejecución. Para abrir CSV se necesita una aplicación compatible, como un lector de hojas de cálculo.

### 1. Descargar el proyecto

Clonar este repositorio desde su URL en GitHub y abrir la carpeta descargada. Los comandos siguientes se ejecutan desde la raíz que contiene `app` y `backend`.

### 2. Configurar la base de datos

Crear una base llamada `monitoreo_silo_db`, por ejemplo desde phpMyAdmin:

```sql
CREATE DATABASE IF NOT EXISTS monitoreo_silo_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Revisar `backend/monitoreosilo/src/main/resources/application.properties` y ajustar URL, usuario y contraseña a la instalación local:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/monitoreo_silo_db
spring.datasource.username=root
spring.datasource.password=
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MariaDBDialect
server.port=8080
```

La configuración actual usa el conector MySQL con un servidor MariaDB y el dialecto MariaDB. `ddl-auto=update` crea o actualiza las tablas de las entidades, pero no carga por sí solo los datos de demostración. No publicar contraseñas reales en el repositorio.

### 3. Ejecutar el backend

1. Abrir `backend/monitoreosilo` en IntelliJ IDEA como proyecto Maven.
2. Esperar la resolución de dependencias.
3. Ejecutar `MonitoreosiloApplication`.
4. Verificar en la consola que el servidor inició en el puerto 8080.
5. Comprobar la carga de datos ficticios: el inicializador Demo existente omite la carga cuando ya encuentra granjas. Si faltan usuarios o silos en una base existente, revisar los datos; no borrar la base sin respaldo.

### 4. Ejecutar Android

1. Abrir `app/MonitoreoSilo` en Android Studio.
2. Sincronizar Gradle.
3. Revisar la URL base en `RetrofitClient`.
4. Seleccionar el módulo `app` y el dispositivo.
5. Ejecutar la aplicación con Run.

En el emulador, la URL usada para el backend del computador es:

```text
http://10.0.2.2:8080/
```

En un celular físico, `10.0.2.2` no identifica el computador. Usar su dirección IP local y el puerto 8080, con ambos dispositivos en una red que permita comunicarse. Revisar el acceso de red y firewall del equipo si no responde. Mantener la barra final requerida por la URL base de Retrofit.

### 5. Usuarios de demostración

Estas credenciales corresponden a los datos de prueba utilizados durante el desarrollo. Deben existir en la base de datos local.

| Rol | RUT | Contraseña de prueba |
| --- | --- | --- |
| Operario | `11111111-1` | `1234` |
| Supervisor | `22222222-2` | `1234` |
| Jefatura | `33333333-3` | `1234` |

## Reglas del estado y las alertas

| Porcentaje disponible | Estado |
| --- | --- |
| Menor a 20 % | CRÍTICO |
| Desde 20 % y menor a 40 % | ADVERTENCIA |
| Desde 40 % | NORMAL |

El backend crea una alerta cuando cambia el estado. Continuar bajando un silo que ya está crítico no crea otra alerta por ese mismo estado. La recuperación a NORMAL también genera un aviso.

El Worker considera la alerta más reciente de cada silo, comprueba que esté sin leer y que su tipo coincida con el estado actual. El gestor evita notificar nuevamente una alerta ya publicada. No se implementaron recordatorios repetidos.

Se solicita una revisión al iniciar una nueva configuración de sesión o granja y después de registrar un movimiento exitoso. Además, existe una revisión periódica de 15 minutos, cuya ejecución puede ser retrasada por Android. Los avisos requieren permiso de notificaciones y conexión con el backend; no son notificaciones push ni tienen entrega instantánea garantizada.

## Uso sin conexión y sesión

Room conserva los silos, movimientos, alertas, granjas y usuarios sincronizados. Si falla la actualización, la aplicación muestra los datos disponibles y un mensaje de conexión. Iniciar una sesión nueva y registrar movimientos requieren el backend; no se implementó una cola de movimientos offline.

La restauración local conserva el ID del usuario y recupera sus datos desde Room, sin almacenar la contraseña. Cerrar sesión elimina la referencia de sesión y cancela las revisiones de alertas. Esta restauración todavía debe verificarse cerrando y abriendo el proceso de la aplicación en un celular.

## Reportes y recursos nativos

Los dos recursos nativos utilizados son las notificaciones y el guardado de reportes mediante el selector de documentos de Android.

Para exportar, ingresar como Jefatura, abrir Resumen, elegir una granja y todos sus silos o uno específico, y pulsar Guardar reporte CSV. El usuario elige la ubicación del archivo. El CSV utiliza punto y coma como separador y UTF-8, e incluye identificación de granja y silo, capacidad, nivel, porcentaje, estado y fecha de actualización.

El reporte contiene niveles guardados; no exporta el histórico de movimientos ni los totales de siete días. Es recomendable actualizar antes de exportar. Abrir último reporte necesita una aplicación compatible instalada y se ofrece después de guardar un archivo; no hay un catálogo permanente de reportes dentro de la app.

## Verificación del proyecto

Comprobaciones realizadas durante el desarrollo:

- Registro de movimientos e historial después de reparar un registro antiguo con fecha nula.
- Consulta y actualización automática de Alertas.
- Recepción de notificaciones y navegación al detalle del silo.
- Aviso de recuperación a NORMAL.
- Selección de granja y silo en Resumen y guardado de CSV.
- Consulta de datos guardados con el backend apagado, durante una sesión abierta.

Pruebas pendientes de cierre:

- Compilar y verificar la última versión de restauración de sesión.
- Forzar detención, abrir sin backend y comprobar acceso a datos con la sesión restaurada.
- Cerrar sesión y comprobar que no se restaure al abrir nuevamente.
- Probar todas las validaciones y los tres roles de forma sistemática.
- Probar permiso de notificaciones rechazado y cancelación del trabajo al cerrar sesión.
- Revisar diseño horizontal y distintos tamaños de pantalla.
- Abrir el CSV y comprobar contenido para una selección individual y todos los silos.


