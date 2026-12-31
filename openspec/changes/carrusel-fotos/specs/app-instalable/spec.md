# Spec Delta

## MODIFIED Requirements

### Requirement: Pantalla de inicio
La app SHALL abrir en una pantalla de inicio que muestra el nombre "Portarretratos" hasta que está lista la primera foto del
carrusel, y dar paso al carrusel sin que haya que tocar nada.

#### Scenario: Una sola entrada
- **WHEN** se revisa qué pantallas de la APK se ofrecen en la lista de aplicaciones
- **THEN** hay una sola, con el nombre "Portarretratos"

#### Scenario: La entrada abre algo que existe
- **WHEN** se revisa qué pantalla abre esa entrada
- **THEN** es una pantalla incluida en el código de la app

#### Scenario: Abrir la app
- **WHEN** en la Xoom, con fotos en la carpeta, se toca "Portarretratos" en la lista de aplicaciones
- **THEN** se ve el texto "Portarretratos" sobre negro, a los 10 segundos ya se ve una foto, y no hay mensajes de error

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `hasOneLauncherEntry`, `launcherEntryOpensAnExistingScreen`

Tested by: device (Abrir la app)

### Requirement: Pantalla completa
La app SHALL ocupar toda la pantalla que Android 4.0.4 le permite a una app, en la pantalla de inicio y en el carrusel.

#### Scenario: Ver la pantalla de inicio completa
- **WHEN** se abre la app en la Xoom y se mira, sin tocar la pantalla, desde que aparece el nombre hasta la segunda foto
- **THEN** no se ve ningún título ni barra de la app, y a los 5 segundos la barra del sistema de abajo está oculta o atenuada y
  sigue así al cambiar la foto

#### Scenario: Volver a la app
- **WHEN** en la Xoom se sale de la app con el botón de inicio, se vuelve a abrir y se espera 5 segundos
- **THEN** no se ve ningún título ni barra de la app, y la barra de abajo está oculta o atenuada

Tested by: device
