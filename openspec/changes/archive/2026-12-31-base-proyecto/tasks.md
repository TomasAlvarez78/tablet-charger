# Tasks

Antes de empezar: el usuario aprobó la propuesta, dio permiso para las descargas, aceptó las licencias, y el SDK está instalado.
En cada tarea, los tests se escriben después del código y van en el mismo commit.

## 1. App mínima

- [x] 1.1 Crear el wrapper de Gradle 8.13, los módulos `core` y `app`, y una APK sin pantallas con `minSdk 15` y firma v1, según `design.md`. `check` arma la APK y les pasa a los tests la APK y su manifiesto final. Correr `./gradlew check` con el JDK actual de la computadora y anotar si arranca. Si AGP no acepta `minSdk 15`, parar y reportar el error, sin cambiar versiones. Se verifica con `./gradlew check` y `ApkTest`: `checkBuildsTheApk`, `supportsApi15`, `hasV1Signature`
- [x] 1.2 Agregar la pantalla de inicio "Portarretratos" en `ui`, a pantalla completa, como única entrada en la lista de aplicaciones. Se verifica con `./gradlew check` y `ApkTest`: `hasOneLauncherEntry`; lo que se ve queda para la prueba en la tablet

## 2. Controles

- [x] 2.1 Pasarles a los tests de `core` las carpetas de código de los dos módulos, declaradas como entradas para que un cambio en `app` los repita. Después, `ArchitectureTest` con las reglas de `design.md` y un ejemplo por cada escenario de módulos, carpetas, ciclos y tamaño. Se verifica con `./gradlew check` y los tests que nombra la spec
- [x] 2.2 Pasarles a los tests de `app` la lista de dependencias resueltas de los dos módulos. Después, `LimitsTest` con las dependencias y los permisos aceptados. Se verifica con `./gradlew check` y `LimitsTest`: `hasOnlyAcceptedDependencies`, `rejectsANewDependency`, `asksForNoPermissions`, `rejectsANewPermission`

## 3. Documentación

- [x] 3.1 Actualizar `AGENTS.md`: el estado, qué hace falta para compilar (JDK 17, paquetes del SDK y, si la tarea 1.1 lo mostró necesario, `JAVA_HOME`) y que `LimitsTest` controla dependencias y permisos. Se verifica siguiendo los comandos escritos y con `./gradlew check` (test: none — solo cambia documentación)

## Workflow follow-up

- `xoom-device-checker` sigue en la Xoom los escenarios "Tested by: device".
- El usuario aprueba el merge y después se archiva el cambio.
