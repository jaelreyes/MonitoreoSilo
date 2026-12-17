# Pruebas de MonitoreoSilo

## Entrega EFT del 17 de diciembre de 2026

**512 pruebas aprobadas** entre 448 unitarias Android, 38 de backend, 25 instrumentadas ordinarias y un recorrido integral real. JaCoCo registró **97,63 %** de cobertura combinada de Repository y ViewModel (1.609 de 1.648 líneas).

Consulta la [guía de pruebas EFT](GUIA_PRUEBAS_EFT.md) para reproducir las comprobaciones y el [README](../../../README.md#compilación-release-y-firma) para verificar el APK definitivo.

---

## Anexo histórico de la evaluación de noviembre

Las secciones 1 a 9 documentan exclusivamente la versión del 29 de noviembre. Sus resultados y su APK son anteriores a la entrega EFT.

**Asignatura:** Desarrollo de Aplicaciones Móviles — DSY1105  
**Autora:** Jael Reyes  
**Fecha de actualización:** 29 de noviembre de 2026

## 1. Objetivo

Verificar la lógica de negocio y presentación de la aplicación Android,
las interacciones principales de la interfaz y el funcionamiento del APK
firmado. Se utilizan datos ficticios y dependencias controladas en las
pruebas automatizadas.

## 2. Herramientas y metodología

| Herramienta               | Propósito                                               |
|---------------------------|---------------------------------------------------------|
| Kotest y JUnit 5          | Pruebas unitarias y aserciones                          |
| MockK                     | Simulación de dependencias y verificación de llamadas   |
| kotlinx-coroutines-test   | Control de corrutinas y ejecución de pruebas asíncronas |
| JaCoCo                    | Medición de cobertura de código                         |
| JUnit 4 y Compose UI Test | Pruebas instrumentadas de interfaz                      |
| Room en memoria           | Persistencia aislada para pruebas de interfaz           |
| Android Studio y Gradle   | Ejecución y generación de informes                      |
| apksigner                 | Verificación criptográfica del APK                      |

Las pruebas unitarias aíslan los componentes mediante dependencias
simuladas. Las pruebas Compose utilizan pantallas reales con datos
controlados, sin depender del servidor real ni de Open-Meteo.

## 3. Pruebas unitarias

| Resultado  | Cantidad |
|------------|---------:|
| Ejecutadas |      424 |
| Aprobadas  |      424 |
| Fallidas   |        0 |
| Errores    |        0 |
| Omitidas   |        0 |

### Distribución por clase de prueba

| Clase                            |   Casos |
|----------------------------------|--------:|
| AlertaRepositoryTest             |      28 |
| AlertaViewModelTest              |      40 |
| AppViewModelFactoryTest          |      11 |
| ClimaRepositoryTest              |       3 |
| ClimaViewModelTest               |       6 |
| ExampleUnitTest                  |       1 |
| GranjaRepositoryTest             |      15 |
| GranjaViewModelTest              |      15 |
| EstimacionConsumoTest            |       4 |
| MovimientoRepositoryTest         |      27 |
| MovimientoViewModelTest          |      16 |
| ResumenViewModelTest             |       7 |
| SeguimientoRepositoryTest        |      26 |
| SeguimientoViewModelTest         |      45 |
| SeleccionMovimientoViewModelTest |      35 |
| SesionViewModelTest              |      57 |
| SiloAdminViewModelTest           |      13 |
| SiloDetailViewModelTest          |       7 |
| SiloListViewModelTest            |      23 |
| SiloRepositoryTest               |      25 |
| UsuarioRepositoryTest            |      20 |
| **Total**                        | **424** |

Se comprueban respuestas exitosas, errores de red y HTTP, validaciones,
estados de carga, persistencia local, selección de granjas y silos,
permisos de presentación, sesiones, movimientos, reposiciones y consulta
meteorológica. Las simulaciones no sustituyen las pruebas de integración
con el servidor.

## 4. Cobertura de código

| Paquete       | Líneas cubiertas / totales | Cobertura de líneas | Instrucciones |       Ramas |
|---------------|---------------------------:|--------------------:|--------------:|------------:|
| Repository    |                  307 / 317 |             96,85 % |       95,88 % |     79,44 % |
| ViewModel     |                1036 / 1059 |             97,83 % |       97,63 % |     92,04 % |
| **Combinado** |            **1343 / 1376** |         **97,60 %** |   **97,28 %** | **90,35 %** |

La cobertura combinada de líneas se calcula como 1343 / 1376 × 100.
Ambos paquetes superan individualmente el 80 % de cobertura de líneas
solicitado para la lógica evaluada. Quedan 33 líneas sin cubrir. La
cobertura de ramas de Repository es inferior al 80 %; no debe
confundirse con la cobertura de líneas. Estos resultados no representan
la cobertura global de toda la aplicación ni garantizan ausencia de
defectos.

## 5. Pruebas instrumentadas

Se ejecutaron en un emulador Android 15 (API 35): 9 pruebas aprobadas,
sin fallos. Ocho corresponden a Compose UI Test y una a la prueba de
contexto Android existente.

| Caso                                                         | Resultado |
|--------------------------------------------------------------|-----------|
| Login: campos vacíos y visibilidad de contraseña             | Aprobado  |
| Login: carga, bloqueo de envío y respuesta 401               | Aprobado  |
| Inicio: acciones por rol y clima ficticio                    | Aprobado  |
| Silos: selección y cancelación de eliminación                | Aprobado  |
| Detalle: historial vacío                                     | Aprobado  |
| Movimiento: validación y confirmación de consumo decimal     | Aprobado  |
| Alertas: filtro de leídas sin resultados                     | Aprobado  |
| Seguimiento: consulta de Jefatura sin acción de programación | Aprobado  |

La revisión de interfaz incluyó también la vista previa de Resumen con
un silo seleccionado y 120 kg; no constituye una prueba de exportación
PDF. La agrupación exacta de escenarios en métodos debe consultarse en
`PantallasComposeTest.kt` y en el informe instrumentado.

## 6. Defecto detectado mediante pruebas

En `MovimientoViewModel`, una actualización de reposiciones pendiente
para un silo podía impedir la actualización de otro silo seleccionado
posteriormente. Se reprodujo el defecto mediante una prueba de regresión
antes de modificar el código.

La corrección cancela la actualización anterior cuando cambia el
contexto, controla la vigencia de los resultados y evita que respuestas
antiguas sobrescriban el estado de la selección actual. Si existe un
movimiento en proceso de guardado, se conserva su contexto original.

Se incorporaron cinco casos adicionales de regresión, incluyendo cambios
rápidos de selección, cancelación y respuestas de guardado posteriores
al cambio de silo. La suite de noviembre alcanzó 424 pruebas aprobadas.

## 7. Reproducción de pruebas

Desde Git Bash, con JDK 21 y el SDK Android configurados, ingresar a
`app/MonitoreoSilo` desde la raíz del repositorio:

``` bash
cd app/MonitoreoSilo
./gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport
```

Para las pruebas instrumentadas, iniciar un emulador compatible y
comprobar que sea el dispositivo de pruebas previsto:

``` bash
./gradlew.bat :app:connectedDebugAndroidTest
```

Los informes se generan dentro del proyecto Android:

| Informe                | Ruta relativa a app/MonitoreoSilo                           |
|------------------------|-------------------------------------------------------------|
| Pruebas unitarias      | `app/build/reports/tests/testDebugUnitTest/index.html`      |
| Cobertura              | `app/build/reports/coverage/test/debug/index.html`          |
| Pruebas instrumentadas | `app/build/reports/androidTests/connected/debug/index.html` |

Los informes son productos generados por Gradle y pueden regenerarse; no
es necesario versionar toda la carpeta build.

## 8. Validación del APK firmado

Se generó un APK release mediante Android Studio y un almacén de claves
JKS. El archivo original `app/release/app-release.apk` se verificó
mediante `apksigner verify --verbose --print-certs`, con resultado
`Verifies`, esquema de firma v2 válido y un firmante RSA de 2048 bits.

Se preparó una copia de entrega denominada `MonitoreoSilo.apk` y se
instaló directamente en un emulador independiente Pixel 6 con Android 15
(API 35), sin utilizar Run para instalar la versión debug.

Durante la revisión manual se confirmó el funcionamiento de la
aplicación y su conexión al backend. Se detectó inicialmente una
incidencia con las notificaciones de silos críticos; después de revisar
su configuración, la autora confirmó su funcionamiento. No se estableció
documentalmente la causa exacta de la incidencia.

La verificación criptográfica se realizó sobre el APK original. Se
recomienda repetirla sobre la copia final de entrega. No se publican
contraseñas ni secretos de firma en esta documentación.


## 9. Alcance y limitaciones

- Las pruebas automatizadas informadas corresponden a Android, no a una
  suite automatizada del backend.
- Las pruebas instrumentadas utilizan dependencias controladas y no
  verifican el servicio meteorológico real.
- La ejecución instrumentada se completó en API 35; la ejecución en API
  37 no pudo completarse por problemas del emulador.
- La cobertura corresponde a Repository y ViewModel, no a toda la
  aplicación.
- La prueba manual del APK no equivale a una auditoría de seguridad ni a
  una validación exhaustiva de todos los dispositivos.
- Las pruebas manuales históricas de octubre se conservan en el README
  principal.
