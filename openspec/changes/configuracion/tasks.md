# Tasks

Antes de empezar: el usuario aprobó la propuesta y sus decisiones. En cada tarea, los tests se escriben después del código y van en el
mismo commit. Los tests que se nombran están en la spec.

## 1. Datos y reglas

- [x] 1.1 Agregar en `core` los valores de la configuración: qué horas valen en `PhotoHours`, y `FrameSettings` con los iniciales, la lectura de un `Map` guardado y las copias con un valor cambiado. Se verifica con `./gradlew check`, `PhotoHoursTest`: `acceptsOnlyAnEndAfterTheStart`, y `FrameSettingsTest`: `startsWithTheInitialValues`, `readsWhatWasSaved`, `replacesDamagedValues`, `changesOnlyTheSwitch`, `keepsTheLastValidHours`
- [x] 1.2 Buscar las carpetas con fotos: `FolderCount` en `core` y `FolderFinder` en `photos`, que se puede abandonar entre una carpeta y otra. Se verifica con `./gradlew check`, `FolderCountTest`: `saysHowManyPhotos`, y `FolderFinderTest`: `findsFoldersWithPhotosUpToThreeLevels`, `countsOnlyLoosePhotos`, `alwaysListsTheChosenFolder`, `changesNothing`

## 2. La app sigue los valores guardados

- [x] 2.1 Hacer que el horario use los valores guardados: `SettingsStore` en `ui`, `FrameSchedule` con un `FrameSettings`, cancelar la alarma en `ScreenPower`, y `StartReceiver` y `MainActivity` con esos valores; quitar las horas de prueba y `BuildConfig` de `app/build.gradle`. Se verifica con `./gradlew check` y `FrameScheduleTest`: `usesTheInitialHours`, que reemplaza a `usesTheRealHours`, `usesTheChosenHours`, `doesNothingWhenDisabled`
- [x] 2.2 Pasar el carrusel de `MainActivity` a `CarouselRunner`, con la carpeta guardada y el mensaje que la nombra. Nada más cambia en lo que se ve. Se verifica con `./gradlew check` y `CarouselRunnerTest`: `namesTheChosenFolder`

## 3. Configuración en la pantalla

- [x] 3.1 Mostrar el engranaje 5 segundos al tocar la pantalla, en `PhotoScreen`, con su dibujo en `res/drawable`, y pedir solo atenuar la barra. Tocarlo todavía no abre nada: se conecta en la 3.2. Se verifica con `./gradlew check` y `ApkTest`: `hasTheGearAsPng`; lo que se ve queda para la prueba en la tablet
- [x] 3.2 Abrir y cerrar la configuración con el interruptor y las horas: `SettingsScreen`, y en `MainActivity` qué se ve, el minuto sin uso, el botón de volver, la barra, abrir directo si está desactivado y aplicar cada cambio en el momento, con el aviso de un horario que no vale. El texto del aviso lo arma `PhotoHours`. Se verifica con `./gradlew check` y `PhotoHoursTest`: `explainsWhichHoursStillApply`; lo que se ve queda para la prueba en la tablet
- [ ] 3.3 Elegir la carpeta: `FolderList` en `ui` y `FolderSearch` en la raíz, y otra ronda con pantalla negra al cambiarla. Se verifica con `./gradlew check` y `FrameSettingsTest`: `changesOnlyTheFolder`; lo que se ve queda para la prueba en la tablet

## 4. Documentación

- [ ] 4.1 Actualizar la documentación: en `AGENTS.md`, el estado, `configuracion` hecho en el orden previsto y sin las horas de prueba al compilar; en `docs/guia.md`, cómo abrir la configuración, las horas y la carpeta elegibles, y desactivar en lugar de "Forzar detención". Se verifica leyéndolos contra la spec y con `./gradlew check` (test: none — solo cambia documentación)

## Workflow follow-up

- `xoom-device-checker` sigue en la Xoom los escenarios "Tested by: device", según "Prueba en la tablet" de `design.md`. Reinicia la tablet o crea la carpeta de prueba solo con un permiso aparte del usuario para cada cosa.
- `horario-pantalla` se archiva antes que este cambio. Después se valida este otra vez.
- Al archivar este, el propósito de la spec `horario-pantalla` pasa de "de 8 a 23 h" a "en el horario elegido": OpenSpec no lo cambia solo.
