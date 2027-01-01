# horario-pantalla Specification

## Purpose

Hace que la Xoom muestre fotos en el horario elegido y duerma de noche, sin que nadie tenga que tocar el botón.

## Requirements

### Requirement: Hora de fotos
Con el portarretratos activado, la app SHALL considerar hora de fotos desde la hora de inicio elegida inclusive hasta la de fin sin
incluirla, todos los días, según la hora local de la tablet. Desactivado, nunca es hora de fotos.

#### Scenario: Los bordes
- **WHEN** el horario es de 8:00 a 23:00 y son las 7:59:59, las 8:00:00, las 22:59:59 y las 23:00:00
- **THEN** es hora de fotos a las 8:00:00 y a las 22:59:59, y no a las 7:59:59 ni a las 23:00:00

#### Scenario: La medianoche
- **WHEN** el horario es de 8:00 a 23:00 y son las 23:59:59 o las 0:00:00
- **THEN** no es hora de fotos

#### Scenario: Las horas de la app
- **WHEN** nadie eligió las horas
- **THEN** empieza a las 8:00 y termina a las 23:00

#### Scenario: Las horas elegidas
- **WHEN** se eligió de 9:30 a 21:15 y son las 9:29, las 9:30, las 21:14 y las 21:15
- **THEN** es hora de fotos a las 9:30 y a las 21:14, y no a las 9:29 ni a las 21:15

Tested by: `core/src/test/java/xoom/frame/core/PhotoHoursTest.java` › `startsAtEightAndEndsAtTwentyThree`, `midnightIsNotPhotoTime`

Tested by: `app/src/test/java/xoom/frame/FrameScheduleTest.java` › `usesTheInitialHours`, `usesTheChosenHours`

### Requirement: Próximo encendido
Con el portarretratos activado, la app SHALL tener programado un solo encendido: la primera hora de inicio que todavía no llegó.
Desactivado, MUST NOT tener ninguno.

#### Scenario: Antes de las 8
- **WHEN** el inicio es a las 8:00 y se calcula a la 1:00 o a las 7:59:59
- **THEN** es a las 8:00 de ese mismo día

#### Scenario: Desde las 8
- **WHEN** el inicio es a las 8:00 y se calcula a las 8:00:00 en punto, a las 15:00 o a las 23:30
- **THEN** es a las 8:00 del día siguiente

#### Scenario: Fin de mes y de año
- **WHEN** el inicio es a las 8:00 y se calcula el 31 de diciembre a las 23:30
- **THEN** es el 1 de enero a las 8:00

#### Scenario: Verlo en la tablet
- **WHEN** en la Xoom se instala la app, se abre activada y se mira `dumpsys alarm`
- **THEN** hay una sola alarma de la app, para la próxima hora de inicio elegida

Tested by: `core/src/test/java/xoom/frame/core/PhotoHoursTest.java` › `nextStartIsTodayBeforeEight`, `nextStartIsTomorrowFromEight`, `nextStartCrossesTheYear`

Tested by: device (Verlo en la tablet)

### Requirement: Encendido a la hora de inicio
Al empezar la hora de fotos, la pantalla SHALL encenderse y mostrar el carrusel sin que nadie toque nada. Si la configuración está
abierta con la pantalla encendida, sigue abierta hasta que se cierre.

#### Scenario: Con la app adelante
- **WHEN** en la Xoom la pantalla se apagó sola con la app adelante, el cable USB está desenchufado y llega la hora de inicio elegida
- **THEN** antes de un minuto la pantalla se enciende y a los 15 segundos se ve una foto, sin la pantalla de bloqueo

#### Scenario: Después de salir de la app
- **WHEN** en la Xoom se sale con el botón de inicio, se apaga la pantalla y llega la hora de inicio elegida
- **THEN** antes de un minuto la pantalla se enciende y a los 15 segundos se ve una foto, sin la pantalla de bloqueo

#### Scenario: Con la app ya a la vista
- **WHEN** en la Xoom la app está a la vista con la pantalla encendida y llega la hora de inicio elegida
- **THEN** el carrusel sigue sin volver a empezar, y antes de un minuto `dumpsys power` muestra que la app mantiene la pantalla

#### Scenario: Con la configuración abierta
- **WHEN** en la Xoom se elige un inicio a 2 minutos y se sigue tocando la configuración hasta que llega
- **THEN** la configuración sigue abierta, y antes de un minuto `dumpsys power` muestra que la app mantiene la pantalla

Tested by: device

### Requirement: Apagado a la hora de fin
Al terminar la hora de fotos, la app SHALL dejar de mantener la pantalla encendida, aunque no cambie la foto en ese momento o esté abierta
la configuración, para que la tablet la apague sola.

#### Scenario: Llega la hora de fin
- **WHEN** en la Xoom, con la app a la vista sin que nadie la toque, llega la hora de fin elegida
- **THEN** antes de un minuto `dumpsys power` muestra que la app ya no mantiene la pantalla, las fotos siguen a la vista, y la pantalla
  se apaga sola entre 5 y 6 minutos y medio después de la hora de fin

#### Scenario: Una noche real
- **WHEN** el usuario deja la app a la vista una noche, con horario de 8:00 a 23:00, y mira la tablet a las 23:10 y a las 8:00
- **THEN** a las 23:10 está apagada, y a las 8:00, o antes de un minuto, se enciende sola con las fotos

Tested by: device

### Requirement: Fotos de noche
Activado y fuera de la hora de fotos, la app SHALL mostrar el carrusel si alguien enciende la pantalla o abre la app, sin impedir que la
tablet se apague sola, y detener el carrusel con la pantalla apagada.

#### Scenario: Encenderla de noche
- **WHEN** en la Xoom, fuera del horario elegido, la pantalla está apagada con la app adelante y se aprieta el botón de encendido
- **THEN** se ven las fotos sin deslizar el bloqueo, y la pantalla se apaga sola entre 5 y 6 minutos después

#### Scenario: Abrir la app de noche
- **WHEN** en la Xoom, fuera del horario elegido, se abre la app y no se la toca más
- **THEN** se ven las fotos, y la pantalla se apaga sola entre 5 y 6 minutos después

#### Scenario: Con la pantalla apagada
- **WHEN** en la Xoom la pantalla se apaga sola con la app adelante y pasan 2 minutos
- **THEN** `dumpsys activity` muestra la app detenida, y su tiempo de procesador casi no aumentó en esos minutos

Tested by: device

### Requirement: Cambios de hora
La app SHALL volver a calcular el próximo encendido cuando cambia la hora o la zona horaria de la tablet, sin que nadie la abra.

#### Scenario: La tablet avisa un cambio
- **WHEN** se revisa de qué avisos de Android se entera la app estando cerrada
- **THEN** están el cambio de hora y el cambio de zona horaria, y quien los recibe está incluido en el código de la app

Tested by: `app/src/test/java/xoom/frame/StartReceiverTest.java` › `hearsClockAndZoneChanges`

### Requirement: Reinicio de la tablet
Después de reiniciar la tablet con el portarretratos activado, la app SHALL programar el próximo encendido sin que nadie la abra y, si es
hora de fotos, mostrar el carrusel. Desactivado, sigue sin hacer nada.

#### Scenario: La tablet avisa el reinicio
- **WHEN** se revisa de qué avisos de Android se entera la app estando cerrada
- **THEN** está el de reinicio terminado, y la app pide el permiso que necesita para recibirlo

#### Scenario: Reiniciar de día
- **WHEN** con permiso expreso del usuario se reinicia la Xoom en hora de fotos, activado, y se esperan 3 minutos sin tocarla
- **THEN** se ven las fotos, y `dumpsys alarm` muestra el próximo encendido. Sin ese permiso no se hace, y se informa que no se vio

Tested by: `app/src/test/java/xoom/frame/StartReceiverTest.java` › `hearsTheEndOfARestart`

Tested by: device (Reiniciar de día)
