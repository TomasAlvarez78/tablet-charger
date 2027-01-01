# Tasks

Antes de empezar: el usuario aprobó la propuesta y sus decisiones. En cada tarea, los tests se escriben después del código y van en el
mismo commit. Los tests que se nombran están en la spec.

## 1. Datos y reglas

- [x] 1.1 Guardar y leer anotaciones: `BatteryRecord` en `core`, con su línea de texto, los cuartos de hora y los 30 días, y `BatteryFile` en `power`, que agrega, lee y recorta. Todavía nadie los usa. Se verifica con `./gradlew check`, `BatteryRecordTest`: `isDueEveryQuarterOfAnHour`, `readsWhatWasSaved`, `rejectsDamagedRecords`, y `BatteryFileTest`: `keepsTheRecordsInOrder`, `startsEmpty`, `skipsDamagedRecords`, `survivesAnUnfinishedRecord`, `dropsRecordsOlderThanThirtyDays`, `keepsRecordsWhenTheDateGoesBack`
- [ ] 1.2 Calcular los tres promedios y sus textos en `BatteryReport`, en `core`. Se verifica con `./gradlew check` y `BatteryReportTest`: `separatesUseFromCharging`, `weighsEachStretchByItsHours`, `measuresTheNight`, `ignoresChargingOutOfSight`, `ignoresAShortCut`, `ignoresAFullBattery`, `ignoresAClockChange`, `ignoresATimeZoneChange`, `ignoresARestart`, `ignoresAGapInUse`, `saysEachAverage`, `saysWhenChargingLosesBattery`, `asksForTwoHoursOfData`

## 2. La app anota y muestra

- [ ] 2.1 Anotar la batería: `BatteryReader` en `power`, `BatteryLog` y `ChargerReceiver` en la raíz, los dos avisos del cargador en el manifiesto, y las llamadas en `MainActivity`. Sin permisos nuevos, y sin tocar `StartReceiver`. Se verifica con `./gradlew check` y `ChargerReceiverTest`: `hearsTheCharger`, `isNotTheOneThatTurnsTheScreenOn`; lo demás queda para la prueba en la tablet
- [ ] 2.2 Mostrar la sección "Batería": los textos de las últimas 20 anotaciones en `BatteryReport`, `BatteryPanel` en `ui`, y su lugar en `SettingsScreen`. Se verifica con `./gradlew check` y `BatteryReportTest`: `saysOneRecord`, `listsTheLastTwentyNewestFirst`, `saysThereAreNoRecords`; lo que se ve queda para la prueba en la tablet

## 3. Documentación

- [ ] 3.1 Actualizar la documentación: en `AGENTS.md`, el estado y `registro-bateria` hecho en el orden previsto; en `docs/guia.md`, qué anota la app, cómo leer la sección "Batería" y usarla para ajustar los horarios de Smart Life, y que Android prende la pantalla al conectar el cargador. Se verifica leyéndolos contra la spec y con `./gradlew check` (test: none — solo cambia documentación)

## Workflow follow-up

- `xoom-device-checker` sigue en la Xoom los escenarios "Tested by: device" en una sola sesión, según "Prueba en la tablet" de `design.md`.
