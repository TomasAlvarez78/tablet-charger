# configuracion Specification

## Purpose

Permite cambiar desde la tablet la carpeta, las horas y si el portarretratos funciona, sin que la configuración se vea mientras pasan
las fotos.

## Requirements

### Requirement: Engranaje escondido
Con las fotos a la vista, o con el mensaje de que no hay, la app SHALL mostrar un engranaje en la esquina de arriba a la derecha al
tocar la pantalla, y esconderlo 5 segundos después del último toque, sin detener ni demorar las fotos.

#### Scenario: Una imagen que Android 4.0.4 conoce
- **WHEN** se arma la APK
- **THEN** el engranaje está incluido como PNG

#### Scenario: Aparece y se va
- **WHEN** en la Xoom pasan las fotos sin que nadie la toque, y se toca una vez el centro de la pantalla
- **THEN** antes no se ve el engranaje, con ese único toque aparece arriba a la derecha, entero y distinguible de la foto, y a los 5 o 6
  segundos ya no está

#### Scenario: Las fotos siguen
- **WHEN** en la Xoom se toca el centro de la pantalla cada 3 segundos durante dos cambios de foto
- **THEN** el engranaje sigue a la vista, y las fotos cambian cada 30 a 35 segundos

#### Scenario: La barra de abajo no cambia
- **WHEN** en la Xoom, con la barra de abajo atenuada, se toca el centro de la pantalla
- **THEN** aparece el engranaje y la barra sigue atenuada

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `hasTheGearAsPng`

Tested by: device (Aparece y se va, Las fotos siguen, La barra de abajo no cambia)

### Requirement: Abrir y cerrar la configuración
La configuración SHALL abrirse solo al tocar el engranaje, o al abrir la app desactivada. Con el portarretratos activado, SHALL
cerrarse y volver a las fotos con el botón de volver, después de un minuto sin uso, o si la app deja de estar a la vista.

#### Scenario: Tocar el engranaje
- **WHEN** en la Xoom se toca la pantalla y después el engranaje
- **THEN** se ven el interruptor, las dos horas y la lista de carpetas, con los valores en uso, y la barra de abajo sin atenuar

#### Scenario: El botón de volver
- **WHEN** en la Xoom, activado y con la configuración abierta, se toca el botón de volver
- **THEN** se vuelve a las fotos sin salir de la app, antes de 10 segundos hay una foto nueva, y a los 5 segundos la barra de abajo está
  atenuada

#### Scenario: Un minuto sin uso
- **WHEN** en la Xoom, activado, se abre la configuración, se la toca a los 40 segundos y no se la toca más
- **THEN** sigue abierta 55 segundos después de ese toque, y a los 65 segundos se ven las fotos

#### Scenario: Salir o apagar la pantalla
- **WHEN** en la Xoom, activado y con la configuración abierta, se apaga la pantalla con el botón y se la enciende; y después se repite
  saliendo con el botón de inicio y volviendo a abrir la app
- **THEN** las dos veces se ven las fotos

Tested by: device

### Requirement: Portarretratos desactivado
La configuración SHALL permitir desactivar el portarretratos. Desactivado, la app MUST NOT mostrar fotos, mantener la pantalla encendida
ni encenderla, hasta que alguien lo active desde la configuración.

#### Scenario: No hay hora de fotos
- **WHEN** está desactivado y son las 12:00, con horario de 8:00 a 23:00
- **THEN** no es hora de fotos y no hay un próximo encendido

#### Scenario: Cambiar solo el interruptor
- **WHEN** se lo desactiva y se lo vuelve a activar
- **THEN** las horas y la carpeta elegidas son las mismas que antes

#### Scenario: Desactivarlo
- **WHEN** en la Xoom, en hora de fotos, se lo desactiva y no se toca más la tablet
- **THEN** antes de 5 segundos `dumpsys power` muestra que la app ya no mantiene la pantalla y `dumpsys alarm` no tiene alarmas de la app;
  la configuración sigue abierta pasado el minuto; y la pantalla se apaga sola entre 5 y 6 minutos después

#### Scenario: Llega la hora de inicio
- **WHEN** en la Xoom se elige un inicio a 4 minutos, se desactiva el portarretratos, se apaga la pantalla con el botón y pasan 6 minutos
- **THEN** la pantalla no se encendió

#### Scenario: Abrir la app desactivada
- **WHEN** en la Xoom, desactivado, se sale con el botón de inicio y se vuelve a abrir la app
- **THEN** se ve la configuración y no las fotos, y el botón de volver sale de la app

#### Scenario: Activarlo
- **WHEN** en la Xoom, en hora de fotos, se lo activa
- **THEN** antes de 5 segundos `dumpsys power` muestra que la app mantiene la pantalla y `dumpsys alarm` tiene una sola alarma de la app,
  para el próximo inicio; y al volver se ven las fotos

#### Scenario: Reiniciar desactivado
- **WHEN** con permiso expreso del usuario se reinicia la Xoom en hora de fotos, desactivado, y se esperan 3 minutos sin tocarla
- **THEN** la app no se abrió, `dumpsys alarm` no tiene alarmas de la app, y al abrirla se ve la configuración con el interruptor
  desactivado. Sin ese permiso no se hace, y se informa que no se vio

Tested by: `app/src/test/java/xoom/frame/FrameScheduleTest.java` › `doesNothingWhenDisabled`

Tested by: `core/src/test/java/xoom/frame/core/FrameSettingsTest.java` › `changesOnlyTheSwitch`

Tested by: device (Desactivarlo, Llega la hora de inicio, Abrir la app desactivada, Activarlo, Reiniciar desactivado)

### Requirement: Elegir las horas
La configuración SHALL permitir elegir la hora de inicio y la de fin, con minutos, entre las 0:00 y las 23:59. Un fin igual o anterior al
inicio MUST NOT aceptarse: la app lo avisa ahí mismo y sigue con el último horario válido.

#### Scenario: Qué horarios valen
- **WHEN** se controlan 8:00 a 23:00, 0:00 a 23:59, 8:00 a 8:01, 8:00 a 8:00, 23:00 a 8:00, y horas fuera del día
- **THEN** valen los tres primeros, y los demás no

#### Scenario: Conservar el último válido
- **WHEN** el horario es de 9:30 a 21:00 y se elige un fin a las 9:30, a las 9:00, y después a las 20:00
- **THEN** sigue de 9:30 a 21:00 con los dos primeros, y pasa a ser de 9:30 a 20:00 con el último

#### Scenario: Qué dice el aviso
- **WHEN** el último horario válido es de 9:05 a 21:00 y se elige uno que no vale
- **THEN** el aviso es "La hora de fin tiene que ser posterior a la de inicio. Sigue valiendo de 9:05 a 21:00."

#### Scenario: El aviso
- **WHEN** en la Xoom, con horario de 8:00 a 23:00, se elige un fin a las 7:00, se mira, se vuelve a las fotos y se abre otra vez la
  configuración
- **THEN** junto a las horas se leía que el fin tiene que ser posterior al inicio y que sigue valiendo de 8:00 a 23:00, `dumpsys alarm` no
  cambió, y al abrirla otra vez el fin está en 23:00

#### Scenario: Vale enseguida
- **WHEN** en la Xoom, en hora de fotos, se elige un inicio 10 minutos después de la hora actual, y después uno anterior a la actual
- **THEN** con el primero, antes de 5 segundos, la app deja de mantener la pantalla y su única alarma es para ese inicio de hoy; con el
  segundo vuelve a mantenerla y la alarma es para mañana

Tested by: `core/src/test/java/xoom/frame/core/PhotoHoursTest.java` › `acceptsOnlyAnEndAfterTheStart`, `explainsWhichHoursStillApply`

Tested by: `core/src/test/java/xoom/frame/core/FrameSettingsTest.java` › `keepsTheLastValidHours`

Tested by: device (El aviso, Vale enseguida)

### Requirement: Elegir la carpeta
La configuración SHALL mostrar las carpetas del almacenamiento de la tablet que tienen fotos, hasta tres niveles, con su ruta y su
cantidad de fotos, y permitir elegir una. La elegida aparece siempre, aunque no exista o no tenga fotos.

#### Scenario: Qué carpetas aparecen
- **WHEN** hay carpetas con fotos en los niveles uno, dos, tres y cuatro, una sin fotos, una oculta y una dentro de `Android`
- **THEN** aparecen solo las de los niveles uno a tres que tienen fotos, ordenadas por su ruta

#### Scenario: Cuántas fotos
- **WHEN** una carpeta tiene fotos con extensiones en mayúsculas y minúsculas, un texto, un archivo oculto y una subcarpeta con fotos
- **THEN** cuenta solo las fotos sueltas que no están ocultas

#### Scenario: La elegida sin fotos
- **WHEN** la carpeta elegida no existe o no tiene fotos
- **THEN** aparece igual en la lista, con 0 fotos

#### Scenario: Cómo se lee la cantidad
- **WHEN** hay carpetas con 0, 1 y 12 fotos
- **THEN** se lee "0 fotos", "1 foto" y "12 fotos" junto a la ruta de cada una

#### Scenario: Buscar no cambia nada
- **WHEN** se arma la lista
- **THEN** los archivos y las carpetas siguen iguales, con las mismas fechas

#### Scenario: Cambiar solo la carpeta
- **WHEN** se elige otra carpeta
- **THEN** el interruptor y las horas siguen como estaban

#### Scenario: Ver la lista
- **WHEN** en la Xoom se abre la configuración
- **THEN** la lista aparece sin que la pantalla deje de responder a los toques, la carpeta en uso está marcada, y su cantidad es la de las
  fotos que tiene

#### Scenario: Elegir otra
- **WHEN** en la Xoom se elige otra carpeta de la lista y se vuelve a las fotos
- **THEN** se ven solo fotos de esa carpeta, sin ninguna de la anterior

Tested by: `app/src/test/java/xoom/frame/photos/FolderFinderTest.java` › `findsFoldersWithPhotosUpToThreeLevels`, `countsOnlyLoosePhotos`, `alwaysListsTheChosenFolder`, `changesNothing`

Tested by: `core/src/test/java/xoom/frame/core/FolderCountTest.java` › `saysHowManyPhotos`

Tested by: `core/src/test/java/xoom/frame/core/FrameSettingsTest.java` › `changesOnlyTheFolder`

Tested by: device (Ver la lista, Elegir otra)

### Requirement: Valores guardados
La app SHALL conservar lo elegido al cerrarla, reiniciar la tablet o actualizar la app. Lo que falte o esté dañado SHALL tomar su valor
inicial: activado, de 8:00 a 23:00 y `DCIM/MarcoFotos`.

#### Scenario: La primera vez
- **WHEN** no hay nada guardado
- **THEN** está activado, de 8:00 a 23:00, con `DCIM/MarcoFotos`

#### Scenario: Lo elegido
- **WHEN** se guarda desactivado, de 9:30 a 21:00 y con otra carpeta, y se vuelve a leer
- **THEN** son esos mismos valores

#### Scenario: Un valor dañado
- **WHEN** lo guardado tiene una hora que no es un número, o un fin anterior al inicio, y el resto está bien
- **THEN** las dos horas son 8:00 y 23:00, y el interruptor y la carpeta son los guardados

#### Scenario: Cerrar la app
- **WHEN** en la Xoom se elige un horario, se cierra la app desde las aplicaciones recientes y se vuelve a abrir
- **THEN** la configuración muestra ese horario

Tested by: `core/src/test/java/xoom/frame/core/FrameSettingsTest.java` › `startsWithTheInitialValues`, `readsWhatWasSaved`, `replacesDamagedValues`

Tested by: device (Cerrar la app)
