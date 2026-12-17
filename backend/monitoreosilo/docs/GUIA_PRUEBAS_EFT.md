# Guía de comprobación de MonitoreoSilo

## Resultados del 17 de diciembre de 2026

| Comprobación | Resultado |
|---|---|
| Android unitarias | 448 aprobadas, sin omisiones |
| Backend | 37 pruebas ordinarias y 1 de integración en MariaDB aprobadas |
| Instrumentadas ordinarias | 25 aprobadas, incluida la repetición del caso PDF tras ajustar la espera del selector |
| Recorrido integral real | 1 aprobado |
| **Total** | **512 pruebas aprobadas** |
| JaCoCo Repository | 345 de 354 líneas, 97,46 % |
| JaCoCo ViewModel | 1.264 de 1.294 líneas, 97,68 % |
| JaCoCo combinado | 1.609 de 1.648 líneas, 97,63 % |
| Compilación | assembleDebug y assembleDebugAndroidTest correctos |

La prueba adicional con MariaDB, Spring Security y MockMvc comprobó el alta inicial, login, lista administrativa y denegación de acceso a silos dentro de una transacción revertida.

En el recorrido independiente de `FlujoRealEftTest`, Android usó Retrofit contra Spring Boot y una instancia independiente de MariaDB con datos ficticios. El recorrido se completó de principio a fin. Se comprobó el guardado del PDF con el selector del sistema, un movimiento con alerta crítica, la notificación y la lectura por el supervisor. Se confirmó en MariaDB la resolución de una incidencia y la cancelación de una reposición. Las verificaciones independientes de Open-Meteo y recuperación repetida corresponden a una etapa anterior y se excluyen del total. El recorrido requiere un emulador aislado y preparar cuentas temporales en la copia. No habilites estos argumentos en la base de entrega. Para una revisión manual sigue los pasos siguientes.

Para regenerar el informe desde app/MonitoreoSilo con Java 21, ejecuta `.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:createDebugUnitTestCoverageReport -x prepararConexionBackend`. Abre `app/build/reports/coverage/test/debug/index.html`. La suite ordinaria del backend usa `.\mvnw.cmd test` en backend/monitoreosilo. La prueba opcional MariaCuentasIT requiere EFT_COPIA, EFT_USUARIO y, si procede, EFT_CLAVE en un entorno protegido. Ejecuta `.\mvnw.cmd "-Dtest=*Test,*Tests,MariaCuentasIT" test` solo en una copia recién migrada sin administradores. El alta transaccional puede consumir un valor de autoincremento aunque se revierta.

## Probar sin intervenir la base original

Usa la copia de ensayo ya migrada y una sola instancia del backend. En una terminal interactiva, desde la raíz del proyecto, utiliza las siguientes instrucciones. Requieren que el servicio MariaDB de XAMPP esté activo y que el puerto 8080 esté libre.

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
Set-Location backend/monitoreosilo
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/monitoreo_eft_20261216_6968510?useSSL=false'
$env:DB_USER = Read-Host 'Usuario local del backend'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña MariaDB' -AsSecureString)).Password
$env:APP_DEMO_ENABLED = 'false'
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none --app.admin.inicial=true
```

La prueba de integración revierte el alta, por lo que aún debes elegir el titular permanente de la copia. Introduce un RUT nuevo y válido, nombre, ID de una granja existente y una contraseña privada. Solo se requiere el inicializador una vez. El backend usa los datos de conexión configurados localmente. No pongas secretos en la línea de comandos.

En la misma terminal, con la URL de la copia todavía configurada, ejecuta el servidor.

```powershell
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --app.demo.enabled=false
```

Android debug utiliza 10.0.2.2 y el puerto 8080 del anfitrión. Usa un emulador Android. El [release definitivo](../../../entregables/MonitoreoSilo.apk) está firmado con la nueva clave EFT. Si ya hay una app firmada con otra clave, utiliza un emulador separado para no perder datos. El emulador de prueba está identificado como EFT_Silo_6968510.

## Recorrido manual recomendado

1. En Registrarse, intenta enviar vacío, prueba un RUT con dígito incorrecto y dos contraseñas distintas. Después solicita un alta válida. El login debe rechazar la cuenta pendiente.
2. Entra como ADMINISTRADOR. Comprueba que el inicio muestra Usuarios, Recuperaciones, Mi perfil y Cerrar sesión. No debe mostrar datos de silos ni accesos operativos. Busca el RUT, filtra por PENDIENTE y selecciona Revisar y aprobar. Verifica la identidad del solicitante antes de asignar granja, rol y confirmar.
3. Inicia sesión con la cuenta aprobada. Comprueba la granja correcta. En el menú abre Mi perfil, modifica el nombre y verifica el cambio al regresar y reabrir la aplicación. Cambia la contraseña. La aplicación debe volver al login y exigir la nueva.
4. Usa ¿Olvidaste tu contraseña? y envía el RUT. El administrador debe abrir Recuperaciones, revisar la identidad fuera de la aplicación y generar el código. Entrégalo en privado sin incluirlo en capturas. El titular puede volver por Ya tengo un código. Comprueba un intento erróneo, una confirmación válida y el rechazo del código ya usado. El código admite cinco intentos y dura diez minutos.
5. En Usuarios, prueba Nuevo usuario, edición y desactivación con cuentas de ensayo. Confirma que se cierra la sesión remota al volver a consultar la API y que la cuenta propia no permite quitarse permisos. Crea otro administrador verificado para recuperar cuentas administrativas.
6. OPERARIO debe ver su granja y registrar movimientos. SUPERVISOR puede cambiar de granja y gestionar reposiciones. Ambos pueden marcar alertas como leídas. JEFATURA consulta las alertas y conserva el CRUD de silos y los informes. Utiliza datos de ensayo y evita eliminar registros históricos.
7. Con un rol operativo, abre Inicio y revisa el permiso de avisos. Comprueba primero el rechazo y después la autorización. Una alerta nueva del nivel correspondiente debe abrir el detalle permitido. Al salir de la cuenta o pasar a ADMINISTRADOR debe cesar la programación de alertas.
8. Con JEFATURA abre Resumen y reportes, elige granja, Reportes y Guardar PDF. Prueba cancelar, guardar en Descargas y abrir el documento. Si falta un visor, la app conserva el archivo y muestra un aviso.

## Migrar la base original solo después de autorización

Este procedimiento describe una operación futura. El DDL de MariaDB tiene commit implícito. Detén las instancias de Spring y cualquier proceso que pueda escribir en la base. Conserva el respaldo de ensayo y crea otro actualizado justo antes de la migración. No mezcles las terminales de ensayo y producción.

1. Desde la raíz del proyecto, en una **terminal nueva**, identifica al usuario autorizado de MariaDB. La opción --password solicita el secreto de forma interactiva. Si la autenticación local no usa contraseña, pulsa Enter en el diálogo del cliente. No escribas secretos en el script.

```powershell
$bin = 'C:\xampp\mysql\bin'
$cuenta = Read-Host 'Usuario autorizado de MariaDB'
$origen = 'monitoreo_silo_db'
$marca = Get-Date -Format 'yyyyMMdd_HHmmss'
$carpeta = Join-Path $env:LOCALAPPDATA "MonitoreoSilo\Respaldos\antes_$marca"
New-Item -ItemType Directory -Path $carpeta -ErrorAction Stop
$respaldo = Join-Path $carpeta 'respaldo.sql'
$opciones = @('--no-defaults','--host=127.0.0.1','--port=3306',"--user=$cuenta",'--password')
& "$bin\mysqldump.exe" @opciones --single-transaction --skip-lock-tables --skip-add-drop-table --hex-blob --default-character-set=utf8mb4 "--result-file=$respaldo" $origen
if ($LASTEXITCODE -ne 0 -or (Get-Item $respaldo).Length -eq 0) { throw 'Respaldo incompleto' }
$control = "monitoreo_eft_$marca"
& "$bin\mysql.exe" @opciones -e "CREATE DATABASE $control CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
if ($LASTEXITCODE -ne 0) { throw 'No se creó el control' }
& "$bin\mysql.exe" @opciones $control -e ("source " + $respaldo.Replace('\','/'))
if ($LASTEXITCODE -ne 0) { throw 'Restauración fallida' }
$tablas = 'alertas','granjas','movimientos','seguimientos_silo','silos','usuarios'
$pares = ($tablas | ForEach-Object { "$origen.$_, $control.$_" }) -join ', '
& "$bin\mysql.exe" @opciones -e "CHECKSUM TABLE $pares EXTENDED"
```

2. Confirma que las sumas de cada par coinciden, que el respaldo corresponde al esquema actual y que no hay tablas nuevas sin verificar. Detente si hay diferencias. Aplica el archivo primero a la nueva copia de control y comprueba que las cuentas previas continúan activas. La carpeta de trabajo debe ser la raíz del repositorio.

```powershell
$sql = (Resolve-Path 'backend/sql/05_cuentas_eft.sql').Path.Replace('\','/')
& "$bin\mysql.exe" @opciones $control -e "source $sql"
if ($LASTEXITCODE -ne 0) { throw 'Revisar migración de control' }
& "$bin\mysql.exe" @opciones $control -e "SHOW CREATE TABLE usuarios; SELECT estado,rol,COUNT(*) FROM usuarios GROUP BY estado,rol"
```

3. Solo tras verificar el control y obtener autorización para modificar la original, ejecuta una vez el mismo archivo sobre el destino explícito. No lo repitas si hay un error. Revisa el esquema y el respaldo antes de decidir cómo proceder.

```powershell
& "$bin\mysql.exe" @opciones monitoreo_silo_db -e "source $sql"
if ($LASTEXITCODE -ne 0) { throw 'Detener el despliegue y revisar el esquema' }
& "$bin\mysql.exe" @opciones monitoreo_silo_db -e "SELECT DATABASE(); SHOW CREATE TABLE usuarios; SELECT estado,rol,COUNT(*) FROM usuarios GROUP BY estado,rol; SELECT COUNT(*) FROM usuarios u LEFT JOIN granjas g ON g.id=u.id_granja WHERE u.estado='ACTIVA' AND g.id IS NULL"
```

4. Verifica recuentos, roles, índice único, estado y cero cuentas activas sin granja. En la terminal nueva, apunta explícitamente al destino autorizado y crea el primer administrador con el backend detenido. Usa una cuenta real nueva con una granja válida y una clave privada. El ID de granja no otorga al administrador permisos operativos.

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/monitoreo_silo_db?useSSL=false'
$env:DB_USER = Read-Host 'Usuario local del backend'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña MariaDB' -AsSecureString)).Password
Set-Location backend/monitoreosilo
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none --app.demo.enabled=false --app.admin.inicial=true
if ($LASTEXITCODE -ne 0) { throw 'Revisar el alta inicial' }
java -jar target/monitoreosilo-0.0.1-SNAPSHOT.jar --app.demo.enabled=false
```

Las URL de este procedimiento corresponden al equipo de desarrollo local. La aplicación y la base no deben exponerse por HTTP en una red pública.
