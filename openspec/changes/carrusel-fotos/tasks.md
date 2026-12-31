# Tasks

Antes de empezar: el usuario aprobó la propuesta. En cada tarea, los tests se escriben después del código y van en el mismo commit.

## 1. Reglas

- [x] 1.1 Agregar `PhotoOrder` en `core`: elige al azar entre las fotos que faltan ver, con el azar como dato, y anota la que se vio. Se verifica con `./gradlew check` y `PhotoOrderTest`: `showsEveryPhotoOncePerRound`, `chanceChangesTheOrder`, `newRoundDoesNotStartWithTheLastPhoto`, `repeatsTheOnlyPhoto`, `keepsAPhotoThatWasNotShownInTheRound`, `addsANewPhotoToTheRound`, `leavesOutARemovedPhoto`
- [x] 1.2 Agregar `PhotoFit` en `core`: reducción al leer, giro y escala de una foto para una pantalla. Se verifica con `./gradlew check` y `PhotoFitTest`: `fitsTheWholePhoto`, `turnsAsTheCameraRecorded`, `leavesOtherPhotosAsTheyAre`, `reducesALargePhoto`, `keepsASmallPhotoSize`
- [ ] 1.3 Agregar `Carousel` en `core`: da la próxima foto que se puede cargar, o ninguna. Se verifica con `./gradlew check` y `CarouselTest`: `skipsWhatDoesNotLoad`, `givesNothingWhenNoPhotoLoads`, `showsAPhotoWhenThereIsOneAgain`

## 2. Carrusel en la app

- [ ] 2.1 Agregar `PhotoFolder` en `photos`: lista los archivos de la carpeta y carga uno reducido y derecho, según `design.md`. Se verifica con `./gradlew check` y `PhotoFolderTest`: `listsOnlyTheFilesOfTheFolder`, `givesNoFilesWithoutAReadableFolder`; la carga de imágenes queda para la prueba en la tablet
- [ ] 2.2 Pasar `MainActivity` a la raíz y agregar `PhotoScreen` en `ui`: carrusel cada 30 segundos, mensaje sin fotos, pantalla encendida, y salir, volver y girar sin perder la ronda. Se verifica con `./gradlew check`, `ApkTest`: `hasOneLauncherEntry`, `launcherEntryOpensAnExistingScreen`, y `LimitsTest`: `asksForNoPermissions`; lo que se ve queda para la prueba en la tablet

## 3. Documentación

- [ ] 3.1 Actualizar el estado y el orden previsto en `AGENTS.md`, con el aviso de que la pantalla no se apaga sola hasta `horario-pantalla`, y la carpeta de fotos en `docs/guia.md`. Se verifica leyéndolos contra la spec y con `./gradlew check` (test: none — solo cambia documentación)

## Workflow follow-up

- `xoom-device-checker` sigue en la Xoom los escenarios "Tested by: device", con los archivos de prueba de `design.md`.
- El usuario aprueba el merge y después se archiva el cambio.
