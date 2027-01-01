# controles-proyecto Specification

## Purpose

Permite comprobar en la computadora, con un solo comando y sin la tablet, que el proyecto compila y respeta los límites de
arquitectura, dependencias y permisos acordados con el usuario.

## Requirements

### Requirement: Un comando comprueba todo
`./gradlew check` SHALL compilar los dos módulos, armar la APK y correr los tests en la computadora, sin una tablet conectada.

#### Scenario: Comprobar sin la tablet
- **WHEN** se ejecuta `./gradlew check` sin una tablet conectada
- **THEN** la APK queda armada, con el código compilado adentro, y los tests corren sobre ella

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `checkBuildsTheApk`

### Requirement: Límites de cada módulo
El control SHALL fallar cuando el código de un módulo usa algo que ese módulo no puede usar, y nombrar el archivo y lo que usa.

#### Scenario: El proyecto cumple
- **WHEN** se controla el código del proyecto
- **THEN** no hay ningún incumplimiento de los límites de módulos, carpetas, importaciones circulares y tamaño

#### Scenario: Android dentro de core
- **WHEN** un archivo de `core` usa algo de `android.*`, con un import o con el nombre completo
- **THEN** el control falla y nombra el archivo y lo que usa

#### Scenario: Algo ajeno dentro de app
- **WHEN** un archivo de `app` importa algo que no es de Java, de Android, de `core` ni de la propia `app`
- **THEN** el control falla y nombra el archivo y el import

#### Scenario: Java que no existe en Android 4.0.4
- **WHEN** un archivo de `core` o de `app` usa `java.time` o `java.util.stream`
- **THEN** el control falla y nombra el archivo y lo que usa

Tested by: `core/src/test/java/xoom/frame/core/ArchitectureTest.java` › `projectFollowsTheRules`, `rejectsAndroidInCore`, `rejectsForeignImportsInApp`, `rejectsJavaMissingInAndroid4`

### Requirement: Límites de cada carpeta de app
El control SHALL fallar cuando `photos`, `power`, `charger` o `ui` se importan entre sí, o cuando hay código de `app` fuera de
esas carpetas y de la raíz.

#### Scenario: Una carpeta importa a otra
- **WHEN** un archivo de una de las cuatro carpetas importa algo de otra de ellas
- **THEN** el control falla y nombra el archivo y el import

#### Scenario: La raíz une las carpetas
- **WHEN** una clase de la raíz de `app` importa algo de las cuatro carpetas
- **THEN** el control lo acepta

#### Scenario: Una carpeta que no está prevista
- **WHEN** hay un archivo de `app` en una carpeta que no es ninguna de las cuatro ni la raíz
- **THEN** el control falla y nombra el archivo

Tested by: `core/src/test/java/xoom/frame/core/ArchitectureTest.java` › `rejectsImportsBetweenAppFolders`, `letsTheRootImportEveryFolder`, `rejectsUnknownAppFolders`

### Requirement: Sin importaciones circulares
El control SHALL fallar cuando siguiendo los imports de un archivo del proyecto se vuelve al mismo archivo.

#### Scenario: Un ciclo de imports
- **WHEN** un archivo importa a otro que, directamente o a través de un tercero, lo importa a él
- **THEN** el control falla y nombra los archivos del ciclo

Tested by: `core/src/test/java/xoom/frame/core/ArchitectureTest.java` › `rejectsImportCycles`

### Requirement: Tamaño máximo de archivo
El control SHALL fallar cuando un archivo Java del proyecto, también de tests, tiene más de 300 líneas.

#### Scenario: En el límite
- **WHEN** un archivo tiene 300 líneas
- **THEN** el control lo acepta

#### Scenario: Pasado del límite
- **WHEN** un archivo tiene 301 líneas
- **THEN** el control falla y nombra el archivo y su cantidad de líneas

Tested by: `core/src/test/java/xoom/frame/core/ArchitectureTest.java` › `accepts300Lines`, `rejects301Lines`

### Requirement: Dependencias aceptadas
El control SHALL fallar cuando el proyecto tiene una dependencia que el usuario no aceptó. Las aceptadas son: ninguna en la app,
y JUnit en los tests, con la que JUnit trae.

#### Scenario: Solo las aceptadas
- **WHEN** se controlan las dependencias de `core` y `app`
- **THEN** la app no tiene ninguna y los tests solo tienen JUnit y la que JUnit trae

#### Scenario: Una dependencia nueva
- **WHEN** se suma una dependencia a la app o a los tests de cualquiera de los dos módulos
- **THEN** el control falla y nombra el módulo y la dependencia

Tested by: `app/src/test/java/xoom/frame/LimitsTest.java` › `hasOnlyAcceptedDependencies`, `rejectsANewDependency`

### Requirement: Permisos aceptados
El control SHALL fallar cuando la APK pide un permiso de Android que el usuario no aceptó. Los aceptados son dos: mantener la tablet
despierta (`WAKE_LOCK`) y enterarse de que se reinició (`RECEIVE_BOOT_COMPLETED`).

#### Scenario: Ningún permiso
- **WHEN** se controlan los permisos que pide la APK
- **THEN** están los dos aceptados y ningún permiso más, tampoco el de internet

#### Scenario: Un permiso nuevo
- **WHEN** la app pasa a pedir un permiso que no está aceptado
- **THEN** el control falla y nombra el permiso

Tested by: `app/src/test/java/xoom/frame/LimitsTest.java` › `asksOnlyForAcceptedPermissions`, `rejectsANewPermission`
