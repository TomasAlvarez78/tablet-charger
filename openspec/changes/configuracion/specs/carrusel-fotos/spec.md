# Spec Delta

## MODIFIED Requirements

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
