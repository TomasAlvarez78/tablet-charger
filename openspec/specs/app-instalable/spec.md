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

### Requirement: Pantalla completa
La app SHALL ocupar toda la pantalla que Android 4.0.4 le permite a una app, en la pantalla de inicio y en el carrusel.

#### Scenario: Ver la pantalla de inicio completa
- **WHEN** se abre la app en la Xoom y se mira, sin tocar la pantalla, desde que aparece el nombre hasta la segunda foto
- **THEN** no se ve ningún título ni barra de la app, y a los 5 segundos la barra del sistema de abajo está oculta o atenuada y
  sigue así al cambiar la foto

#### Scenario: Volver a la app
- **WHEN** en la Xoom se sale de la app con el botón de inicio, se vuelve a abrir y se espera 5 segundos
- **THEN** no se ve ningún título ni barra de la app, y la barra de abajo está oculta o atenuada

#### Scenario: Apagar y encender la pantalla
- **WHEN** en la Xoom, con la app adelante, se apaga la pantalla con el botón, se espera 10 segundos, se la enciende y se esperan 5
  segundos, tres veces seguidas
- **THEN** cada vez se ve la app sin la pantalla de bloqueo, y la barra de abajo está oculta o atenuada y sigue así a los 30 segundos

Tested by: device
