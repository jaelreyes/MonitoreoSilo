# MonitoreoSilo

## Desarrollo de Aplicaciones Móviles – EFT DSY1105

**Estudiante:** Jael Reyes  
**Institución:** Duoc UC  
**Asignatura:** Desarrollo de Aplicaciones Móviles

## Descripción del proyecto

MonitoreoSilo es una aplicación móvil desarrollada para facilitar el control del alimento almacenado en silos de granjas avícolas.

La aplicación permite consultar los niveles de alimento, registrar movimientos, revisar alertas, programar reposiciones y generar reportes. Su objetivo es facilitar el seguimiento de los silos y ayudar a prevenir la falta de alimento en las granjas.

El proyecto está desarrollado en Kotlin con Jetpack Compose para Android, conectado a un backend desarrollado en Java con Spring Boot y una base de datos MariaDB.

## Objetivos

- Facilitar el monitoreo de los niveles de alimento.
- Registrar cargas, descargas y consumos.
- Identificar silos con niveles críticos de alimento.
- Facilitar la comunicación entre los distintos usuarios.
- Mantener un historial de los movimientos realizados.
- Generar reportes para apoyar la toma de decisiones.

## Roles de usuario

La aplicación cuenta con cuatro roles, cada uno con diferentes permisos y funcionalidades.

| Rol | Funcionalidades |
|---|---|
| Operario | Consulta los silos de su granja, registra movimientos, recibe reposiciones, informa incidencias y revisa alertas. |
| Supervisor | Consulta las granjas, revisa alertas, gestiona incidencias y programa reposiciones de alimento. |
| Jefatura | Consulta las granjas, administra los silos y genera reportes PDF. |
| Administrador | Administra usuarios, aprueba solicitudes de registro, asigna roles y granjas, activa o desactiva cuentas y gestiona la recuperación de contraseñas. |

Todos los usuarios pueden consultar su perfil, modificar su nombre, cambiar su contraseña y cerrar sesión.

## Funcionalidades principales

### Gestión de cuentas

- Inicio y cierre de sesión.
- Registro de nuevos usuarios.
- Aprobación de solicitudes de registro.
- Recuperación de contraseña mediante un código entregado por un administrador.
- Modificación de perfil.
- Cambio de contraseña.
- Administración de usuarios, roles y granjas.
- Activación y desactivación de cuentas.

### Gestión de silos

- Listado de silos por granja.
- Búsqueda por código.
- Filtros según el estado del silo.
- Consulta de capacidad y cantidad de alimento disponible.
- Visualización del porcentaje de ocupación.
- Creación, edición y eliminación de silos por Jefatura.
- Validación de los datos ingresados.

Solo se pueden eliminar silos que no tengan historial asociado.

### Movimientos de alimento

- Registro de cargas.
- Registro de descargas.
- Registro de consumos.
- Historial de movimientos.
- Filtros por tipo de movimiento y fecha.
- Registro de observaciones.
- Consulta del nivel anterior y posterior a cada movimiento.

### Alertas

La aplicación utiliza tres estados para identificar la cantidad de alimento disponible en cada silo.

| Estado | Nivel de alimento |
|---|---|
| Normal | Mayor al 30 % |
| Advertencia | Entre el 20 % y el 30 % |
| Crítico | Menor al 20 % |

Cuando un silo cambia de estado, el backend genera una alerta.

Los operarios y supervisores pueden revisar y marcar las alertas como leídas. Jefatura puede consultarlas.

### Seguimiento y reposiciones

- Registro de incidencias.
- Resolución de incidencias por el supervisor.
- Programación de reposiciones.
- Registro de cantidades recibidas y pendientes.
- Recepción parcial de alimento.
- Seguimiento y cierre de reposiciones.

### Resumen y reportes

Jefatura puede consultar un resumen de los silos y generar reportes PDF que incluyen:

- Granja seleccionada.
- Cantidad de alimento disponible.
- Capacidad de los silos.
- Estado de cada silo.
- Movimientos de los últimos siete días.
- Consumo diario estimado.
- Duración estimada del alimento, cuando existen datos suficientes.

Los reportes pueden guardarse en el dispositivo y abrirse mediante una aplicación compatible con PDF.

## Tecnologías utilizadas

| Tecnología | Uso en el proyecto |
|---|---|
| Kotlin | Lenguaje de programación de Android. |
| Jetpack Compose | Desarrollo de las interfaces. |
| Material Design 3 | Diseño visual de la aplicación. |
| Navigation Compose | Navegación entre pantallas. |
| Room | Almacenamiento local de datos. |
| Retrofit | Comunicación con las API. |
| StateFlow | Manejo del estado de las pantallas. |
| WorkManager | Revisión de alertas en segundo plano. |
| Java 21 | Lenguaje utilizado en el backend. |
| Spring Boot | Desarrollo de los servicios REST. |
| Spring Security | Seguridad y permisos de usuarios. |
| Spring Data JPA | Comunicación con la base de datos. |
| MariaDB | Base de datos del servidor. |
| Open-Meteo | Consulta de información meteorológica. |
| Git y GitHub | Control de versiones. |
| Kotest, JUnit y MockK | Pruebas automatizadas. |
| Compose UI Test | Pruebas de interfaz. |
| JaCoCo | Medición de cobertura de pruebas. |

## Arquitectura MVVM

Para organizar el código de Android se utiliza el patrón MVVM (Model - View - ViewModel).

- **Model:** contiene las clases que representan los datos de la aplicación, como usuarios, granjas, silos y movimientos.
- **View:** corresponde a las pantallas desarrolladas con Jetpack Compose.
- **ViewModel:** maneja el estado de las pantallas, las validaciones y las acciones realizadas por el usuario.
- **Repository:** se encarga de obtener y guardar los datos utilizando Retrofit y Room.

Esta organización permite separar la interfaz de la lógica de la aplicación, facilitando el mantenimiento del código y la realización de pruebas.

### Flujo de datos

```text
Pantalla (Jetpack Compose)
          |
      ViewModel
          |
      Repository
       /      \
    Room     Retrofit
                |
           Spring Boot
                |
             MariaDB
```

## Programación orientada a objetos

Durante el desarrollo se aplicaron conceptos de programación orientada a objetos.

- **Clases y objetos:** se utilizan clases como Silo, Usuario, Granja y Movimiento para representar los datos.
- **Encapsulamiento:** los ViewModel mantienen sus estados internos privados y permiten que las pantallas consulten los estados necesarios.
- **Herencia:** RegistroViewModel, PerfilViewModel, RecuperacionViewModel y UsuarioAdminViewModel heredan funcionalidades comunes de CuentaViewModel.
- **Polimorfismo:** AppViewModelFactory implementa la interfaz ViewModelProvider.Factory y permite crear distintos ViewModel. También se utilizan interfaces para trabajar con Retrofit y realizar pruebas con datos simulados.

## Estructura del proyecto

```text
MonitoreoSilo/
├── app/
│   └── MonitoreoSilo/
│       └── app/
│           └── src/
│               ├── main/
│               ├── test/
│               └── androidTest/
├── backend/
│   ├── monitoreosilo/
│   └── sql/
├── entregables/
│   └── MonitoreoSilo.apk
└── README.md
```

### Android

| Carpeta | Contenido |
|---|---|
| model | Clases de datos. |
| data | Base de datos Room y DAO. |
| network | Configuración de Retrofit y servicios API. |
| repository | Obtención y almacenamiento de datos. |
| ui/screen | Pantallas de la aplicación. |
| ui/viewmodel | ViewModel y lógica de las pantallas. |
| ui/navigation | Navegación entre pantallas. |
| notificaciones | Gestión de notificaciones. |

### Backend

| Carpeta | Contenido |
|---|---|
| model | Entidades de la base de datos. |
| controller | Endpoints REST. |
| repository | Acceso a MariaDB. |
| service | Lógica y validaciones del backend. |
| dto | Datos enviados y recibidos mediante la API. |
| seguridad | Autenticación y permisos. |

## Persistencia de datos

La aplicación utiliza dos tipos de almacenamiento.

### Almacenamiento local

Se utiliza Room para guardar información en el dispositivo Android.

Esto permite consultar información previamente sincronizada cuando el backend no está disponible, siempre que exista una sesión vigente.

### Almacenamiento externo

Se utiliza MariaDB para almacenar la información principal del sistema.

El backend desarrollado con Spring Boot permite consultar, registrar, modificar y eliminar información según los permisos de cada usuario.

Las operaciones que modifican información requieren conexión con el backend.

## Recursos nativos de Android

### Notificaciones

Se utilizan notificaciones locales para informar al usuario cuando existen alertas relacionadas con los silos.

Para su funcionamiento se utilizan:

- NotificationManager.
- Canales de notificaciones.
- Permiso POST_NOTIFICATIONS.
- WorkManager.

Al seleccionar una notificación, la aplicación permite acceder al detalle del silo correspondiente.

Las notificaciones requieren conexión con el backend y los permisos correspondientes. No son notificaciones push y pueden presentar retrasos debido al funcionamiento de Android en segundo plano.

### Generación y almacenamiento de PDF

Se utiliza PdfDocument para generar reportes desde la aplicación.

Mediante el selector de archivos de Android, el usuario puede elegir dónde guardar el documento.

### Portapapeles

El administrador puede copiar el código de recuperación de contraseña utilizando el portapapeles de Android.

## Diseño y navegación

La aplicación utiliza Material Design 3 y cuenta con:

- Logo propio de MonitoreoSilo.
- Tema claro y oscuro.
- Colores para identificar los estados de los silos.
- Iconos y mensajes informativos.
- Navegación según el rol del usuario.
- Animaciones y transiciones entre pantallas.
- Formularios con mensajes de error.
- Adaptación de las pantallas a distintas orientaciones.

## Validación de formularios

Los formularios cuentan con validaciones para evitar el ingreso de información incorrecta.

Algunos ejemplos son:

- Campos obligatorios.
- Validación del RUT.
- Confirmación de contraseña.
- Contraseñas de al menos ocho caracteres, con letras y números.
- Cantidades mayores a cero.
- Capacidad del silo válida.
- Control de cantidades disponibles.
- Validación de fechas de reposición.
- Descripciones obligatorias en incidencias.
- Observaciones de hasta 500 caracteres.

Las validaciones se realizan mediante los ViewModel y clases de validación, separando esta lógica de las pantallas.

El backend también verifica los datos y los permisos antes de realizar cambios en la base de datos.

## API REST propia

El backend fue desarrollado con Spring Boot y permite la comunicación entre Android y MariaDB mediante servicios REST.

La aplicación utiliza Retrofit para realizar las solicitudes al backend.

**URL base desde el emulador:**

```text
http://10.0.2.2:8080/api/
```

### Autenticación y perfil

| Método | Endpoint | Descripción |
|---|---|---|
| POST | /api/auth/login | Iniciar sesión. |
| POST | /api/auth/logout | Cerrar sesión. |
| POST | /api/auth/registro | Solicitar registro. |
| POST | /api/auth/recuperacion/solicitar | Solicitar recuperación de contraseña. |
| POST | /api/auth/recuperacion/confirmar | Confirmar nueva contraseña. |
| GET | /api/usuarios/me | Consultar perfil. |
| PUT | /api/usuarios/me | Modificar perfil. |
| PUT | /api/usuarios/me/password | Cambiar contraseña. |
| GET | /api/usuarios | Consultar usuario autenticado. |
| GET | /api/usuarios/{id} | Consultar usuario por ID. |

### Administración de usuarios

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/admin/usuarios | Listar usuarios. |
| POST | /api/admin/usuarios | Crear usuario. |
| GET | /api/admin/granjas | Consultar granjas disponibles. |
| PUT | /api/admin/usuarios/{id} | Modificar usuario. |
| PATCH | /api/admin/usuarios/{id}/estado | Cambiar estado del usuario. |
| GET | /api/admin/recuperaciones | Consultar solicitudes de recuperación. |
| POST | /api/admin/usuarios/{id}/recuperacion | Generar código de recuperación. |

### Granjas y silos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/granjas | Listar granjas. |
| GET | /api/granjas/{id} | Consultar granja. |
| GET | /api/silos | Listar silos. |
| GET | /api/silos/{id} | Consultar silo. |
| GET | /api/silos/granja/{idGranja} | Listar silos por granja. |
| POST | /api/silos | Crear silo. |
| PUT | /api/silos/{id} | Modificar silo. |
| DELETE | /api/silos/{id} | Eliminar silo sin historial. |

### Movimientos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/movimientos | Listar movimientos. |
| GET | /api/movimientos/silo/{idSilo} | Consultar movimientos de un silo. |
| POST | /api/movimientos | Registrar movimiento. |

### Alertas

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/alertas | Listar alertas. |
| GET | /api/alertas/no-leidas | Consultar alertas pendientes. |
| PUT | /api/alertas/{id}/marcar-leida | Marcar alerta como leída. |

### Seguimientos

| Método | Endpoint | Descripción |
|---|---|---|
| GET | /api/seguimientos/silo/{idSilo} | Consultar seguimientos. |
| POST | /api/seguimientos | Registrar seguimiento. |
| PUT | /api/seguimientos/{id}/cerrar | Cerrar seguimiento. |

El acceso a los endpoints depende del rol y los permisos del usuario.

## API externa: Open-Meteo

Se incorporó la API pública Open-Meteo para mostrar información del clima actual de Melipilla en la pantalla de inicio de los roles operativos.

La información presentada incluye:

- Temperatura.
- Humedad.
- Velocidad del viento.
- Condición meteorológica.

**URL base:**

```text
https://api.open-meteo.com/
```

**Endpoint:**

```text
GET /v1/forecast
```

**Parámetros utilizados:**

- latitude
- longitude
- current

Para consumir esta API se utiliza Retrofit mediante las siguientes clases:

- ClimaApiService.
- ClimaRetrofitClient.
- ClimaRepository.
- ClimaViewModel.

La API externa utiliza una conexión independiente del backend de MonitoreoSilo.

La información meteorológica es referencial y no corresponde a sensores instalados en los silos.

Sitio oficial: [Open-Meteo](https://open-meteo.com/)

## Seguridad

La aplicación utiliza Spring Security para controlar el acceso a los servicios del backend.

Se implementaron las siguientes medidas:

- Autenticación mediante token.
- Permisos según el rol y la granja.
- Protección de las contraseñas mediante BCrypt.
- Almacenamiento seguro del token en Android.
- Vencimiento de sesión.
- Recuperación de contraseña mediante códigos temporales de un solo uso.
- Validación de permisos en el backend.

Las contraseñas y claves privadas no se incluyen en el repositorio.

## Pruebas automatizadas

Se realizaron pruebas para comprobar el funcionamiento de la lógica de la aplicación, los servicios del backend y las interfaces.

### Pruebas unitarias

Se utilizaron Kotest, JUnit y MockK para probar los Repository y ViewModel.

Algunas funcionalidades evaluadas fueron:

- Inicio y cierre de sesión.
- Registro y recuperación de cuentas.
- Validación de formularios.
- Creación, edición y eliminación de silos.
- Registro de movimientos.
- Gestión de alertas.
- Seguimientos y reposiciones.
- Consumo de la API externa.
- Manejo de errores.

### Pruebas de interfaz

Se utilizó Compose UI Test para comprobar el funcionamiento de las pantallas, formularios, botones y mensajes de validación.

### Pruebas de integración

Se realizaron pruebas utilizando un emulador, un backend de prueba y una base de datos independiente para comprobar la comunicación entre los distintos componentes.

### Resultados finales

| Tipo de prueba | Pruebas aprobadas |
|---|---:|
| Pruebas unitarias Android | 448 |
| Pruebas del backend | 38 |
| Pruebas instrumentadas Android | 25 |
| Prueba de integración completa | 1 |
| **Total** | **512** |

### Cobertura de pruebas

Se utilizó JaCoCo para medir la cobertura de líneas de código de los Repository y ViewModel.

| Componente | Cobertura |
|---|---:|
| Repository | 97,46 % |
| ViewModel | 97,68 % |
| **Cobertura combinada** | **97,63 %** |

Los resultados corresponden a las pruebas realizadas para la entrega EFT del 17 de diciembre de 2026.

### Ejecución de pruebas Android

Desde la carpeta `app/MonitoreoSilo`, ejecutar:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Para generar el informe de cobertura:

```powershell
.\gradlew.bat :app:createDebugUnitTestCoverageReport
```

El informe se encuentra en:

```text
app/build/reports/coverage/test/debug/index.html
```

Para ejecutar las pruebas instrumentadas habituales, iniciar un emulador de pruebas y ejecutar:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest -x prepararConexionBackend
```

Las pruebas de integración real requieren un entorno independiente y no deben ejecutarse sobre la base de datos utilizada para la entrega.

### Ejecución de pruebas del backend

Desde la carpeta `backend/monitoreosilo`, ejecutar:

```powershell
.\mvnw.cmd test
```

Los procedimientos de las pruebas especiales y de integración se encuentran en la documentación complementaria.

## Instalación y ejecución del proyecto

### Requisitos

- Android Studio.
- IntelliJ IDEA.
- Java JDK 21.
- Android SDK 37.1.
- Emulador Android, recomendado API 35.
- XAMPP con MariaDB.
- Conexión a Internet para descargar dependencias y consultar Open-Meteo.

La aplicación admite Android API 24 o superior.

### 1. Descargar el proyecto

Clonar el repositorio:

```bash
git clone https://github.com/jaelreyes/MonitoreoSilo.git
```

También se puede descargar el código desde GitHub mediante la opción Code → Download ZIP.

### 2. Configurar la base de datos

1. Abrir XAMPP.
2. Iniciar el servicio MySQL.
3. Abrir phpMyAdmin o un cliente de MariaDB.
4. Crear una base de datos vacía llamada `monitoreo_silo_db`.
5. Importar el siguiente archivo:

```text
backend/sql/01_instalacion_eft.sql
```

Este script crea las tablas necesarias y una granja inicial.

Si ya existe una base de datos de la versión anterior, se debe realizar un respaldo y seguir las instrucciones de actualización de la guía técnica. No se debe volver a importar el script de instalación sobre una base de datos existente.

### 3. Configurar el backend

1. Abrir IntelliJ IDEA.
2. Abrir la carpeta `backend/monitoreosilo`.
3. Seleccionar Java 21 como JDK.
4. Esperar la carga de las dependencias de Maven.
5. Configurar las variables de entorno de la aplicación.

| Variable | Valor |
|---|---|
| DB_USER | Usuario local de MariaDB. |
| DB_PASSWORD | Contraseña local de MariaDB, si corresponde. |
| SPRING_DATASOURCE_URL | jdbc:mysql://127.0.0.1:3306/monitoreo_silo_db?useSSL=false |

Las credenciales dependen de la configuración de cada computador.

### 4. Crear el primer administrador

Este paso se realiza solamente cuando se utiliza una base de datos nueva que todavía no tiene un administrador.

Desde la carpeta `backend/monitoreosilo`, con Java 21 y las variables de conexión configuradas, ejecutar:

```powershell
.\mvnw.cmd package
```

Luego ejecutar:

```powershell
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none --app.demo.enabled=false --app.admin.inicial=true
```

El programa solicitará:

- Nombre.
- RUT válido.
- ID de una granja existente.
- Contraseña y confirmación.

Una vez creado el administrador, no es necesario repetir este procedimiento.

Desde la aplicación, el administrador podrá crear los demás usuarios y asignarles sus roles y granjas.

### 5. Ejecutar el backend

En IntelliJ IDEA, abrir la configuración de ejecución de `MonitoreosiloApplication`.

Utilizar los siguientes argumentos:

```text
--server.address=127.0.0.1 --app.demo.enabled=false
```

Ejecutar la clase principal:

```text
MonitoreosiloApplication.java
```

El backend debe iniciar en el puerto 8080.

### 6. Ejecutar la aplicación Android

1. Abrir Android Studio.
2. Abrir la carpeta `app/MonitoreoSilo`.
3. Esperar la sincronización de Gradle.
4. Iniciar el emulador.
5. Presionar Run.
6. Iniciar sesión con un usuario registrado.

Es necesario mantener XAMPP y el backend funcionando para utilizar las funcionalidades que requieren conexión con MariaDB.

## APK firmado

Para la entrega EFT se generó un APK firmado mediante Android Studio.

**Archivo de entrega:**

[Descargar MonitoreoSilo.apk](entregables/MonitoreoSilo.apk)

### Datos de firma

| Campo | Información |
|---|---|
| Archivo JKS | MonitoreoSilo-EFT.jks |
| Alias | monitoreosilo_eft |
| Variante | release |
| Versión | 1.0 |
| Algoritmo | RSA 2048 bits |
| Esquema de firma | APK Signature Scheme v2 |

La clave JKS se encuentra fuera del repositorio, en la carpeta:

```text
../ClavesAndroid/MonitoreoSilo-EFT.jks
```

La clave privada se incluye por separado en la entrega académica y no se publica en GitHub.

### Proceso de firma

1. Abrir Android Studio.
2. Seleccionar Build → Generate Signed Bundle / APK.
3. Seleccionar APK.
4. Seleccionar el archivo JKS.
5. Ingresar el alias y las contraseñas correspondientes.
6. Seleccionar la variante release.
7. Generar el APK.

La configuración de Gradle también permite utilizar las siguientes variables de entorno para realizar la firma:

- SILO_JKS_PATH
- SILO_KEY_ALIAS
- SILO_STORE_PASSWORD
- SILO_KEY_PASSWORD

Las contraseñas no se encuentran escritas en el código fuente.

### Verificación del APK

El APK fue verificado mediante la herramienta apksigner de Android SDK.

Resultados:

- Firma digital válida.
- APK Signature Scheme v2 verificado.
- Un firmante.
- Clave RSA de 2048 bits.
- Instalación y funcionamiento comprobados en un emulador.

**SHA-256 del certificado:**

```text
e1fc85ef8a15e7b578c97472591a6d66d553bb4e830ad993ba24036842658248
```

**SHA-256 del APK:**

```text
76250ce03f34bfe6c0c2909398c6ceeceee8d19c555cd3888d5c5d5bcff4befe
```

Para esta entrega se creó una nueva clave de firma. Si el dispositivo tiene instalada una versión anterior firmada con otra clave, es necesario desinstalarla antes de instalar el nuevo APK.

### Instalación del APK

1. Iniciar XAMPP y el backend.
2. Iniciar un emulador Android.
3. Descargar el APK desde la carpeta entregables.
4. Arrastrar el APK hacia el emulador o instalarlo mediante ADB.
5. Abrir MonitoreoSilo.
6. Iniciar sesión.

El APK está configurado para conectarse al backend local desde el emulador Android. Para utilizarlo en un teléfono físico es necesario adaptar la configuración de conexión.

## Control de versiones

Durante el desarrollo se utilizó Git y GitHub para registrar los cambios realizados en el proyecto.

Los commits permiten mantener un historial de las funcionalidades incorporadas, correcciones, pruebas y documentación.

Repositorio:

https://github.com/jaelreyes/MonitoreoSilo

## Limitaciones

- La aplicación requiere conexión con el backend para iniciar sesión y registrar cambios.
- La consulta sin conexión depende de la información guardada previamente en Room.
- Al reiniciar el backend, los usuarios deben iniciar sesión nuevamente.
- La recuperación de contraseña requiere la asistencia de un administrador. No se realiza mediante correo electrónico ni SMS.
- Los códigos de recuperación dejan de estar disponibles al reiniciar el backend.
- La información meteorológica requiere conexión a Internet.
- Las notificaciones dependen de los permisos y del funcionamiento de Android en segundo plano.
- La apertura de reportes requiere una aplicación compatible con PDF.
- La generación de reportes de varias páginas aún no ha sido comprobada.
- El backend está configurado para un entorno local de desarrollo.

## Documentación complementaria

- [Endpoints del backend](backend/monitoreosilo/docs/ENDPOINTS_MONITOREOSILO.md)
- [Gestión de cuentas EFT](backend/monitoreosilo/docs/CUENTAS_EFT.md)
- [Documentación de pruebas](backend/monitoreosilo/docs/PRUEBAS_MONITOREOSILO.md)
- [Guía de pruebas EFT](backend/monitoreosilo/docs/GUIA_PRUEBAS_EFT.md)

## Conclusión

MonitoreoSilo permitió aplicar los conocimientos adquiridos durante la asignatura Desarrollo de Aplicaciones Móviles, integrando el desarrollo de interfaces con Jetpack Compose, arquitectura MVVM, almacenamiento local, servicios REST, bases de datos, recursos nativos y pruebas automatizadas.

El proyecto cuenta con cuatro roles de usuario, conexión con un backend propio, consumo de una API externa y un APK firmado para su instalación.

Durante el desarrollo se realizaron distintas pruebas y correcciones para mejorar el funcionamiento de la aplicación y cumplir con los objetivos planteados.

---

**Jael Reyes**  
Desarrollo de Aplicaciones Móviles – DSY1105  
Duoc UC – 2026