# app-instalable Specification

## Purpose

Asegura que la app de portarretratos se puede instalar en la Motorola Xoom con Android 4.0.4 y que abre en su pantalla de
inicio.

## Requirements

### Requirement: Instalación en Android 4.0.4
La app SHALL poder instalarse en una Xoom MZ604 con Android 4.0.4 (API 15).

#### Scenario: La APK admite API 15
- **WHEN** se arma la APK
- **THEN** declara API 15 como versión mínima de Android

#### Scenario: La APK lleva la firma que conoce Android 4.0.4
- **WHEN** se arma la APK
- **THEN** contiene una firma v1

#### Scenario: Instalar en la tablet
- **WHEN** con la Xoom conectada por USB y la depuración activada se ejecuta `adb install -r` con la APK armada
- **THEN** `adb` responde `Success` y "Portarretratos" aparece en la lista de aplicaciones

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `supportsApi15`, `hasV1Signature`

Tested by: device (Instalar en la tablet)

### Requirement: Pantalla de inicio
La app SHALL abrir en una pantalla de inicio que muestra el nombre "Portarretratos", sin otras funciones.

#### Scenario: Una sola entrada
- **WHEN** se revisa qué pantallas de la APK se ofrecen en la lista de aplicaciones
- **THEN** hay una sola, con el nombre "Portarretratos"

#### Scenario: Abrir la app
- **WHEN** en la Xoom se toca "Portarretratos" en la lista de aplicaciones
- **THEN** se ve la pantalla de inicio con el texto "Portarretratos", y sigue abierta a los 10 segundos, sin mensajes de error

Tested by: `app/src/test/java/xoom/frame/ApkTest.java` › `hasOneLauncherEntry`

Tested by: device (Abrir la app)

### Requirement: Pantalla completa
La pantalla de inicio SHALL ocupar toda la pantalla que Android 4.0.4 le permite a una app.

#### Scenario: Ver la pantalla de inicio completa
- **WHEN** se abre la app en la Xoom y se espera 5 segundos sin tocar la pantalla
- **THEN** no se ve ningún título ni barra de la app, y la barra del sistema de abajo está oculta o atenuada

#### Scenario: Volver a la app
- **WHEN** en la Xoom se sale de la app con el botón de inicio, se vuelve a abrir y se espera 5 segundos
- **THEN** la pantalla se ve igual que la primera vez, con la barra de abajo oculta o atenuada

Tested by: device
