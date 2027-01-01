# carrusel-fotos Specification

## Purpose

Muestra en la Xoom, una tras otra y sin intervención, las fotos que el usuario eligió, enteras y sin modificarlas.

## Requirements

### Requirement: Carpeta de fotos
El carrusel SHALL mostrar las fotos que están directamente en la carpeta elegida en la configuración, y ninguna de otro lugar. Si nadie
eligió, es `DCIM/MarcoFotos`, en el almacenamiento de la tablet.

#### Scenario: Archivos de la carpeta
- **WHEN** la carpeta tiene archivos y una subcarpeta con otros archivos
- **THEN** el carrusel toma los archivos de la carpeta, y no la subcarpeta ni lo que hay en ella

#### Scenario: Ver las fotos elegidas
- **WHEN** en la Xoom se abre la app y se mira una ronda completa
- **THEN** se ven tantas fotos distintas como fotos hay en la carpeta

Tested by: `app/src/test/java/xoom/frame/photos/PhotoFolderTest.java` › `listsOnlyTheFilesOfTheFolder`

Tested by: device (Ver las fotos elegidas)

### Requirement: Solo lectura
La app MUST NOT borrar, mover ni modificar las fotos ni ningún otro archivo del almacenamiento, tampoco al buscar carpetas o elegir otra.

#### Scenario: Sin permiso para escribir
- **WHEN** se controlan los permisos que pide la APK
- **THEN** no está el de escribir en el almacenamiento, sin el que Android no deja modificar la carpeta

#### Scenario: La carpeta queda igual
- **WHEN** en la Xoom se comparan la cantidad de archivos, sus tamaños y sus fechas antes de abrir la app, y después de una ronda y de
  abrir la configuración
- **THEN** son los mismos

Tested by: `app/src/test/java/xoom/frame/LimitsTest.java` › `asksOnlyForAcceptedPermissions`

Tested by: device (La carpeta queda igual)

### Requirement: Tiempo de cada foto
El carrusel SHALL mostrar cada foto 30 segundos y pasar solo a la siguiente. La foto anterior sigue a la vista mientras se carga
la nueva.

#### Scenario: Pasar de foto
- **WHEN** en la Xoom se mira el carrusel durante cinco cambios de foto, sin tocar la pantalla
- **THEN** cada cambio llega entre 30 y 35 segundos después del anterior, sin una pantalla vacía en el medio

Tested by: device

### Requirement: Orden al azar sin repetir
El carrusel SHALL elegir cada foto al azar entre las que todavía no se vieron en la ronda, y empezar otra ronda cuando se vieron
todas.

#### Scenario: Una ronda
- **WHEN** hay 10 fotos y se muestran 10
- **THEN** se ve cada una exactamente una vez

#### Scenario: El azar cambia el orden
- **WHEN** se arman rondas de las mismas fotos con distinto azar
- **THEN** no salen todas en el mismo orden

#### Scenario: Entre dos rondas
- **WHEN** hay dos fotos o más y termina una ronda
- **THEN** la primera de la ronda nueva no es la última que se vio

#### Scenario: Una sola foto
- **WHEN** hay una sola foto
- **THEN** es la que se muestra siempre

#### Scenario: Una foto que no llegó a verse
- **WHEN** se elige una foto y se sale de la app antes de que se vea
- **THEN** esa foto sigue pendiente en la ronda

Tested by: `core/src/test/java/xoom/frame/core/PhotoOrderTest.java` › `showsEveryPhotoOncePerRound`, `chanceChangesTheOrder`, `newRoundDoesNotStartWithTheLastPhoto`, `repeatsTheOnlyPhoto`, `keepsAPhotoThatWasNotShownInTheRound`

### Requirement: Cambios en la carpeta
El carrusel SHALL tener en cuenta las fotos que se suman o se sacan mientras funciona, desde el cambio de foto siguiente y sin
reiniciar la app.

#### Scenario: Una foto nueva
- **WHEN** se suma una foto en medio de una ronda
- **THEN** se ve en esa misma ronda, sin repetir las que ya se vieron

#### Scenario: Una foto que ya no está
- **WHEN** se saca de la carpeta una foto que todavía no se vio
- **THEN** no se elige, y la ronda sigue con las demás

#### Scenario: Sumar y sacar en la tablet
- **WHEN** con el carrusel en marcha se copia una foto de prueba a la carpeta de la Xoom, se espera a verla y se la borra
- **THEN** aparece antes de que se repita otra foto, y después de borrarla no vuelve a aparecer en una ronda completa

Tested by: `core/src/test/java/xoom/frame/core/PhotoOrderTest.java` › `addsANewPhotoToTheRound`, `leavesOutARemovedPhoto`

Tested by: device (Sumar y sacar en la tablet)

### Requirement: Archivos que no se pueden mostrar
El carrusel SHALL saltear en el momento un archivo dañado o que no es una foto, y mostrar otra foto en su lugar.

#### Scenario: Saltear un archivo
- **WHEN** toca un archivo que no se puede abrir como foto y hay otras que sí
- **THEN** se muestra una de las otras en ese mismo cambio

#### Scenario: Archivos malos en la tablet
- **WHEN** con el carrusel en marcha se copian a la carpeta de la Xoom un `.jpg` de prueba dañado y un archivo de texto, y se
  mira una ronda completa
- **THEN** siguen pasando las fotos, sin mensajes de error, y la app no se cierra

Tested by: `core/src/test/java/xoom/frame/core/CarouselTest.java` › `skipsWhatDoesNotLoad`

Tested by: device (Archivos malos en la tablet)

### Requirement: Sin fotos para mostrar
Cuando no hay ninguna foto que se pueda mostrar, la app SHALL seguir abierta con el mensaje "No hay fotos para mostrar en" y la carpeta
elegida, y volver a buscar en ella cada 30 segundos.

#### Scenario: El mensaje nombra la carpeta
- **WHEN** la carpeta elegida es `Pictures/Viajes` y no tiene fotos
- **THEN** el mensaje es "No hay fotos para mostrar en Pictures/Viajes"

#### Scenario: Carpeta que falta, vacía o que no se puede leer
- **WHEN** la carpeta no existe, no tiene archivos o el almacenamiento no está disponible
- **THEN** la búsqueda termina sin fotos y sin error

#### Scenario: Ninguna se puede abrir
- **WHEN** la carpeta solo tiene archivos que no se pueden abrir como foto
- **THEN** se prueba cada uno una vez y la búsqueda termina sin foto

#### Scenario: Vuelven las fotos
- **WHEN** una búsqueda terminó sin foto y en la siguiente hay una que se puede abrir
- **THEN** se muestra esa foto

#### Scenario: Ver el mensaje en la tablet
- **WHEN** con permiso expreso del usuario se crea en la Xoom una carpeta de prueba con una imagen generada, se la elige, se le cambia el
  nombre, se espera un cambio de foto y se le devuelve el nombre
- **THEN** se ve el mensaje con esa carpeta, un toque muestra el engranaje, y a los 35 segundos o menos de devolverle el nombre aparece la
  imagen. Sin ese permiso no se hace, y se informa que no se vio

Tested by: `app/src/test/java/xoom/frame/CarouselRunnerTest.java` › `namesTheChosenFolder`

Tested by: `app/src/test/java/xoom/frame/photos/PhotoFolderTest.java` › `givesNoFilesWithoutAReadableFolder`

Tested by: `core/src/test/java/xoom/frame/core/CarouselTest.java` › `givesNothingWhenNoPhotoLoads`, `showsAPhotoWhenThereIsOneAgain`

Tested by: device (Ver el mensaje en la tablet)

### Requirement: Fotos enteras
El carrusel SHALL mostrar cada foto entera, centrada, sin deformarla y lo más grande que entre en la pantalla, con negro en lo que
sobra.

#### Scenario: Distintas formas
- **WHEN** se calcula el tamaño de una foto apaisada, una vertical y una panorámica para la pantalla
- **THEN** las tres entran enteras, conservan su proporción y llegan a dos bordes opuestos

#### Scenario: Ver una foto entera
- **WHEN** en la Xoom se ve una foto vertical y una foto de prueba más chica que la pantalla
- **THEN** cada una se ve centrada, sin recortes ni deformación, llega a dos bordes opuestos y el resto es negro

Tested by: `core/src/test/java/xoom/frame/core/PhotoFitTest.java` › `fitsTheWholePhoto`

Tested by: device (Ver una foto entera)

### Requirement: Fotos derechas
El carrusel SHALL respetar el giro de 90, 180 o 270 grados que la cámara anota en la foto (EXIF). Sin esa anotación, la foto se
muestra como está guardada.

#### Scenario: Giro anotado
- **WHEN** una foto tiene anotado un giro de 90, 180 o 270 grados
- **THEN** se gira esa cantidad, y su tamaño se calcula ya girada

#### Scenario: Sin giro
- **WHEN** una foto no tiene giro anotado, o tiene un valor desconocido
- **THEN** no se gira

#### Scenario: Ver una foto girada
- **WHEN** en la Xoom se ve una foto de prueba con un giro de 90 grados anotado y una marca que indica cuál es su lado de arriba
- **THEN** la marca queda arriba

Tested by: `core/src/test/java/xoom/frame/core/PhotoFitTest.java` › `turnsAsTheCameraRecorded`, `leavesOtherPhotosAsTheyAre`

Tested by: device (Ver una foto girada)

### Requirement: Memoria limitada
La app SHALL reducir cada foto al tamaño de la pantalla al cargarla, y no acumular las que ya mostró.

#### Scenario: Una foto grande
- **WHEN** se calcula cómo cargar una foto más grande que la pantalla
- **THEN** se lee con menos de cuatro veces los puntos que ocupa en la pantalla, y queda guardada con el tamaño en que se ve

#### Scenario: Una foto chica
- **WHEN** se calcula cómo cargar una foto más chica que la pantalla
- **THEN** se guarda con su tamaño original, sin agrandarla en memoria

#### Scenario: Dos rondas en la tablet
- **WHEN** en la Xoom pasan dos rondas completas
- **THEN** la app no se cerró, no hay errores por falta de memoria, y al final de la segunda ronda no usa claramente más memoria que
  al final de la primera

Tested by: `core/src/test/java/xoom/frame/core/PhotoFitTest.java` › `reducesALargePhoto`, `keepsASmallPhotoSize`

Tested by: device (Dos rondas en la tablet)

### Requirement: Pantalla encendida
Con el portarretratos activado, la app SHALL mantener la pantalla encendida mientras está a la vista en la hora de fotos elegida, sin
impedir que se apague con el botón.

#### Scenario: Sin tocar la tablet
- **WHEN** en la Xoom la app está a la vista en hora de fotos y pasa, sin tocarla, más tiempo que el del apagado automático de la
  tablet
- **THEN** la pantalla sigue encendida con el carrusel, y `dumpsys power` o `dumpsys window` muestra que es la app quien la mantiene

#### Scenario: Apagarla a mano
- **WHEN** en hora de fotos, con la app a la vista, se aprieta el botón de encendido y se espera un minuto
- **THEN** la pantalla se apaga y sigue apagada

Tested by: device

### Requirement: Salir y volver
El carrusel SHALL detenerse cuando la app no está a la vista o está abierta la configuración, y seguir con la misma ronda al volver. Si se
eligió otra carpeta, empieza una ronda nueva.

#### Scenario: Volver al carrusel
- **WHEN** en la Xoom se sale con el botón de inicio, se espera un minuto y se vuelve a abrir la app
- **THEN** sigue el carrusel, las fotos cambian cada 30 a 35 segundos y no se repite ninguna hasta completar la ronda

#### Scenario: Girar la tablet
- **WHEN** se gira la Xoom con el carrusel en marcha
- **THEN** la foto que se veía se acomoda a la pantalla, entera, y el carrusel sigue sin empezar de nuevo

Tested by: device
