# Spec Delta

## MODIFIED Requirements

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
