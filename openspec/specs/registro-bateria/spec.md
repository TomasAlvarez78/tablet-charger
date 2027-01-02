# registro-bateria Specification

## Purpose

Anota cómo cambia la batería de la tablet y lo resume, para ajustar los horarios del cargador con datos en lugar de estimaciones.

## Requirements

### Requirement: Cuándo se anota
Con el portarretratos activado, la app SHALL anotar la batería al quedar a la vista, al dejar de estarlo, al activarlo, y en los minutos 0, 15, 30 y 45 de
cada hora mientras está a la vista. Desactivado, MUST NOT anotar nada.

#### Scenario: Los cuartos de hora
- **WHEN** son las 10:00, las 10:14, las 10:15, las 10:16, las 10:30 y las 10:45
- **THEN** toca anotar a las 10:00, las 10:15, las 10:30 y las 10:45, y no en las otras

#### Scenario: Abrir y salir
- **WHEN** en la Xoom, activado, se abre la app, se sale con el botón de inicio y se la vuelve a abrir
- **THEN** hay tres anotaciones nuevas, con la hora de cada momento y el porcentaje, la temperatura y el voltaje de `dumpsys battery`

#### Scenario: Esperar un cuarto de hora
- **WHEN** en la Xoom, en hora de fotos y activado, las fotos están a la vista cuando llega un minuto 0, 15, 30 o 45
- **THEN** antes de un minuto hay una anotación nueva, y las fotos siguieron pasando

#### Scenario: Desactivado
- **WHEN** en la Xoom se desactiva el portarretratos, se sale con el botón de inicio y se vuelve a abrir la app
- **THEN** no hay anotaciones nuevas, la configuración sigue mostrando las anteriores, y al activarlo hay una nueva

Tested by: `core/src/test/java/xoom/frame/core/BatteryRecordTest.java` › `isDueEveryQuarterOfAnHour`

Tested by: device (Abrir y salir, Esperar un cuarto de hora, Desactivado)

### Requirement: Cambios del cargador
Con el portarretratos activado, la app SHALL anotar la batería cuando se conecta o se corta el cargador, aunque esté cerrada. Por ese aviso
MUST NOT encender la pantalla, mantenerla encendida, abrirse ni mantener despierta la tablet.

#### Scenario: La tablet avisa
- **WHEN** se revisa de qué avisos de Android se entera la app estando cerrada
- **THEN** están el de cargador conectado y el de cargador desconectado, y quien los recibe está incluido en el código de la app

#### Scenario: No es un encendido
- **WHEN** se revisa quién recibe los avisos del cargador
- **THEN** no es el mismo que recibe la alarma, el reinicio y los cambios de hora, que es el que enciende la pantalla y abre la app

#### Scenario: Conectar y cortar
- **WHEN** en la Xoom, activada, con el USB desenchufado y las fotos a la vista, se conecta el cargador, se espera un minuto y se lo
  desconecta
- **THEN** hay una anotación con cargador y otra sin cargador, cada una a menos de un minuto de ese momento

#### Scenario: Con la pantalla apagada
- **WHEN** en la Xoom, activada, fuera del horario elegido y con el USB desenchufado, se apaga la pantalla con el botón, se conecta el
  cargador, se vuelve a apagar la pantalla con el botón y se desconecta el cargador
- **THEN** al desconectarlo la pantalla sigue apagada, están las dos anotaciones, y `dumpsys power` no muestra que la app mantenga la
  pantalla ni la tablet. Si la pantalla se prendió al conectar, lo hizo Android: no es una falla

Tested by: `app/src/test/java/xoom/frame/ChargerReceiverTest.java` › `hearsTheCharger`, `isNotTheOneThatTurnsTheScreenOn`

Tested by: device (Conectar y cortar, Con la pantalla apagada)

### Requirement: No despertar para anotar
La app MUST NOT despertar la tablet para anotar: mientras duerme no programa ninguna alarma para eso.

#### Scenario: Una sola alarma
- **WHEN** en la Xoom, activada y con anotaciones hechas, se mira `dumpsys alarm`
- **THEN** la única alarma de la app es la del próximo inicio

Tested by: device

### Requirement: Registro guardado
La app SHALL guardar las anotaciones en su espacio privado de la tablet y conservarlas al cerrarla, reiniciar la tablet o actualizar la
app. Una anotación dañada o a medio escribir SHALL ignorarse sin perder las demás.

#### Scenario: Guardar y leer
- **WHEN** se guardan dos anotaciones y se vuelven a leer
- **THEN** están las dos, en el mismo orden y con los mismos valores

#### Scenario: Sin registro
- **WHEN** todavía no se guardó nada
- **THEN** la lista está vacía y no hay error

#### Scenario: Una anotación dañada
- **WHEN** en el registro hay un texto que no es una anotación, una con un porcentaje de 150 y una cortada en su último número, entre otras
  sanas
- **THEN** se leen todas las sanas y ninguna de las tres

#### Scenario: Cortada al final
- **WHEN** la última anotación quedó a medio escribir y se guarda otra
- **THEN** la nueva se lee bien, igual que las anteriores a la cortada

Tested by: `core/src/test/java/xoom/frame/core/BatteryRecordTest.java` › `readsWhatWasSaved`, `rejectsDamagedRecords`

Tested by: `app/src/test/java/xoom/frame/power/BatteryFileTest.java` › `keepsTheRecordsInOrder`, `startsEmpty`, `skipsDamagedRecords`, `survivesAnUnfinishedRecord`

### Requirement: Treinta días
La app SHALL borrar las anotaciones de más de 30 días cuando queda a la vista, y conservar las demás.

#### Scenario: Lo viejo se va
- **WHEN** hay anotaciones de hace 31 días, de hace 29 días y de hoy
- **THEN** quedan las dos últimas, y ningún otro archivo cambia

#### Scenario: La fecha vuelve atrás
- **WHEN** hay anotaciones de hoy y la fecha de la tablet pasa a ser un año anterior
- **THEN** no se borra ninguna

Tested by: `app/src/test/java/xoom/frame/power/BatteryFileTest.java` › `dropsRecordsOlderThanThirtyDays`, `keepsRecordsWhenTheDateGoesBack`

### Requirement: Promedios por hora
La app SHALL calcular cuánto cambia la batería por hora en tres casos, sin mezclarlos: en uso sin cargador, en uso con cargador, y dormida o
fuera de la app sin cargador. Es la suma de los cambios dividida por la suma de las horas de los tramos que cuentan. Un tramo son
anotaciones seguidas del mismo caso, y cuenta si dura 30 minutos o más. En uso, pasar más de 20 minutos sin anotaciones corta el tramo.

#### Scenario: En uso y al cargar
- **WHEN** en uso la batería baja de 80 % a 68 % en 2 horas sin cargador, y después sube de 68 % a 92 % en 2 horas con cargador
- **THEN** en uso baja 6,0 % por hora, y al cargar sube 12,0 % por hora

#### Scenario: Tramos de distinto largo
- **WHEN** en uso baja 12 % en un tramo de 3 horas y 2 % en otro de 1 hora
- **THEN** en uso baja 3,5 % por hora

#### Scenario: Una noche
- **WHEN** la app deja de verse a las 23:05 con 80 %, vuelve a las 8:05 con 71 %, y no hubo cargador
- **THEN** dormida baja 1,0 % por hora, y los otros dos promedios no cambian

#### Scenario: Cargar dormida
- **WHEN** el cargador se conecta y se corta mientras la app no está a la vista
- **THEN** el rato con cargador no entra en ningún promedio

#### Scenario: Un corte corto
- **WHEN** a la mitad de una carga en uso de 4 horas el cargador se corta 2 minutos y vuelve
- **THEN** esos 2 minutos no entran en el promedio en uso, y los dos tramos de carga cuentan para el de carga

#### Scenario: Batería llena
- **WHEN** en uso con cargador pasa de 75 % a 99 % en 2 horas y después sigue 3 horas en 100 %
- **THEN** al cargar sube 12,0 % por hora: solo cuenta el rato anterior al 100 %

#### Scenario: Cambia la hora
- **WHEN** entre dos anotaciones en uso la hora de la tablet se adelanta o se atrasa más de un minuto
- **THEN** el rato entre esas dos no entra en ningún promedio, y el resto sí

#### Scenario: Cambia la zona horaria
- **WHEN** entre dos anotaciones cambia la zona horaria de la tablet, pero no el momento
- **THEN** los promedios son los mismos

#### Scenario: Reiniciar
- **WHEN** la tablet se reinicia entre dos anotaciones
- **THEN** el rato entre esas dos no entra en ningún promedio

#### Scenario: Un hueco en uso
- **WHEN** estando en uso pasan 3 horas sin anotaciones, como al desactivar el portarretratos
- **THEN** esas 3 horas no entran en ningún promedio

Tested by: `core/src/test/java/xoom/frame/core/BatteryReportTest.java` › `separatesUseFromCharging`, `weighsEachStretchByItsHours`, `measuresTheNight`, `ignoresChargingOutOfSight`, `ignoresAShortCut`, `ignoresAFullBattery`, `ignoresAClockChange`, `ignoresATimeZoneChange`, `ignoresARestart`, `ignoresAGapInUse`

### Requirement: Cómo se leen los promedios
Cada promedio SHALL decir si sube o baja y cuánto por hora, con un decimal. Con menos de 2 horas sumadas de ese caso, SHALL decir que
todavía no hay datos suficientes en lugar de un número.

#### Scenario: Con datos
- **WHEN** en uso baja 6,1 % por hora, al cargar sube 12,3 % por hora, y dormida no cambió en 9 horas
- **THEN** se lee "En uso: baja 6,1 % por hora", "Al cargar, en uso: sube 12,3 % por hora" y "Dormida o fuera de la app: no cambia"

#### Scenario: Cargando pero bajando
- **WHEN** con el cargador conectado la batería baja 2,0 % por hora
- **THEN** se lee "Al cargar, en uso: baja 2,0 % por hora"

#### Scenario: Faltan datos
- **WHEN** los tramos en uso que cuentan suman 1 hora y 59 minutos, y después 2 horas
- **THEN** primero se lee "En uso: todavía no hay datos suficientes", y después el promedio

Tested by: `core/src/test/java/xoom/frame/core/BatteryReportTest.java` › `saysEachAverage`, `saysWhenChargingLosesBattery`, `asksForTwoHoursOfData`

### Requirement: Sección Batería
La configuración SHALL mostrar una sección "Batería" con los tres promedios y las últimas 20 anotaciones, la más nueva arriba, según lo
anotado al abrirla.

#### Scenario: Cómo se lee una anotación
- **WHEN** hay una anotación del 1 de enero a las 14:15 con 78 %, con cargador, 31,2 °C y 4050 mV, y otra igual sin cargador
- **THEN** se lee "01/01 14:15 · 78 % · con cargador · 31,2 °C · 4,05 V", y en la otra "sin cargador"

#### Scenario: Las últimas 20
- **WHEN** hay 25 anotaciones
- **THEN** se ven las 20 últimas, empezando por la más nueva

#### Scenario: Ninguna anotación
- **WHEN** no hay anotaciones
- **THEN** se lee "Todavía no hay anotaciones"

#### Scenario: Verla en la tablet
- **WHEN** en la Xoom se abre la configuración con anotaciones hechas
- **THEN** se abre en menos de 2 segundos, debajo de las horas se ven "Batería", los tres promedios enteros y las anotaciones, que se pueden
  deslizar si no entran, y el interruptor, las horas y la lista de carpetas se siguen viendo y usando

Tested by: `core/src/test/java/xoom/frame/core/BatteryReportTest.java` › `saysOneRecord`, `listsTheLastTwentyNewestFirst`, `saysThereAreNoRecords`

Tested by: device (Verla en la tablet)
