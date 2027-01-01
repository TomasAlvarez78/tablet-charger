# Spec Delta

## MODIFIED Requirements

### Requirement: Pantalla de inicio
Con el portarretratos activado, la app SHALL abrir en una pantalla de inicio que muestra el nombre "Portarretratos" hasta que está lista
la primera foto del carrusel, y dar paso al carrusel sin que haya que tocar nada. Desactivado, SHALL abrir en la configuración.

#### Scenario: Una sola entrada
- **WHEN** se revisa qué pantallas de la APK se ofrecen en la lista de aplicaciones
- **THEN** hay una sola, con el nombre "Portarretratos"

#### Scenario: La entrada abre algo que existe
- **WHEN** se revisa qué pantalla abre esa entrada
- **THEN** es una pantalla incluida en el código de la app

#### Scenario: Abrir la app
- **WHEN** en la Xoom, activado y con fotos en la carpeta, se toca "Portarretratos" en la lista de aplicaciones
- **THEN** se ve el texto "Portarretratos" sobre negro, a los 10 segundos ya se ve una foto, y no hay mensajes de error

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `hasOneLauncherEntry`, `launcherEntryOpensAnExistingScreen`

Tested by: device (Abrir la app)
