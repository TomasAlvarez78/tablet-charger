# Spec Delta

## MODIFIED Requirements

### Requirement: Solo lectura
La app MUST NOT borrar, mover ni modificar los archivos de la carpeta de fotos.

#### Scenario: Sin permiso para escribir
- **WHEN** se controlan los permisos que pide la APK
- **THEN** no está el de escribir en el almacenamiento, sin el que Android no deja modificar la carpeta

#### Scenario: La carpeta queda igual
- **WHEN** en la Xoom se comparan la cantidad de archivos, sus tamaños y sus fechas antes de abrir la app y después de una ronda
- **THEN** son los mismos

Tested by: `app/src/test/java/xoom/frame/LimitsTest.java` › `asksOnlyForAcceptedPermissions`

Tested by: device (La carpeta queda igual)

### Requirement: Pantalla encendida
La app SHALL mantener la pantalla encendida mientras está a la vista entre las 8:00 y las 23:00, sin impedir que se apague con el
botón.

#### Scenario: Sin tocar la tablet
- **WHEN** en la Xoom la app está a la vista en hora de fotos y pasa, sin tocarla, más tiempo que el del apagado automático de la
  tablet
- **THEN** la pantalla sigue encendida con el carrusel, y `dumpsys power` o `dumpsys window` muestra que es la app quien la mantiene

#### Scenario: Apagarla a mano
- **WHEN** en hora de fotos, con la app a la vista, se aprieta el botón de encendido y se espera un minuto
- **THEN** la pantalla se apaga y sigue apagada

Tested by: device
