# Tasks

Antes de empezar: el usuario aprobó la propuesta y decidió sobre cada permiso. En cada tarea, los tests se escriben después del código
y van en el mismo commit.

## 1. Reglas

- [x] 1.1 Agregar `PhotoHours` en `core`: con los minutos de inicio y fin, dice si una hora es de fotos y cuándo es el próximo inicio. Se verifica con `./gradlew check` y `PhotoHoursTest`: `startsAtEightAndEndsAtTwentyThree`, `midnightIsNotPhotoTime`, `nextStartIsTodayBeforeEight`, `nextStartIsTomorrowFromEight`, `nextStartCrossesTheYear`

## 2. Horario en la app

- [x] 2.1 Mantener la pantalla encendida solo en hora de fotos: las horas en `BuildConfig`, `FrameSchedule` en la raíz, `ScreenPower` en `power`, y en `MainActivity` el control de cada minuto, sacar el bloqueo y atenuar la barra 2 segundos después de recuperar el foco, según `design.md`. Se verifica con `./gradlew check` y `FrameScheduleTest`: `usesTheRealHours`; lo que se ve queda para la prueba en la tablet
- [x] 2.2 Encender a las 8: alarma programada desde `FrameSchedule`, `StartReceiver` con los cambios de hora y de zona, `MainActivity` como `singleTask` y el permiso `WAKE_LOCK`, aceptado en `LimitsTest`. Se verifica con `./gradlew check`, `StartReceiverTest`: `hearsClockAndZoneChanges`, y `LimitsTest`: `asksOnlyForAcceptedPermissions`, que reemplaza a `asksForNoPermissions`, y `rejectsANewPermission`, con ejemplos que no estén aceptados; el encendido queda para la prueba en la tablet
- [x] 2.3 Seguir el horario después de un reinicio: `StartReceiver` recibe el aviso, con el permiso `RECEIVE_BOOT_COMPLETED`, aceptado en `LimitsTest`. Se verifica con `./gradlew check`, `StartReceiverTest`: `hearsTheEndOfARestart`, y `LimitsTest`: `asksOnlyForAcceptedPermissions`

## 3. Documentación

- [x] 3.1 Actualizar la documentación: en `AGENTS.md`, el estado sin el aviso de que la pantalla no se apaga sola, el orden previsto con `horario-pantalla` hecho y `configuracion` enseguida después, y cómo compilar con horas de prueba; en `docs/guia.md`, el horario automático en lugar de la frase del botón, y "Forzar detención" para frenar la app. Se verifica leyéndolos contra la spec y con `./gradlew check` (test: none — solo cambia documentación)

## Workflow follow-up

- `xoom-device-checker` sigue en la Xoom los escenarios "Tested by: device", en el orden de "Prueba en la tablet" de `design.md`. Reinicia la tablet solo con un permiso aparte del usuario.
- El usuario mira la noche real, aprueba el merge y después se archiva el cambio.
