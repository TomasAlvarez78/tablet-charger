# Trabajar en tablet-charger

Convierte una Motorola Xoom MZ604 (Android 4.0.4, API 15) en un portarretratos: muestra fotos de 8 a 23 h, duerme de noche y,
más adelante, controla su carga con un módulo DOMO-18-1G. El cableado y las mediciones están en `docs/guia.md`.

Estado: la app muestra el carrusel de fotos y sigue el horario: enciende la pantalla a las 8 h y desde las 23 h deja que la
tablet la apague sola. El próximo cambio es `configuracion`.

## Lo que nunca debe hacer

- Usar internet. La app solo puede hablar con el módulo DOMO, por la red local.
- Guardar en git o mostrar en un log la clave local del DOMO, la red WiFi o las fotos.
- Borrar, mover o modificar las fotos.
- Dejar el cargador encendido sin límite: cada encendido lleva una cuenta regresiva.
- Sumar dependencias. Las de la app son cero; en los tests, solo JUnit.

Si un cambio necesita algo de esto, parar y preguntar.

## Dónde va cada cosa

| Módulo | Qué tiene | Puede importar |
|---|---|---|
| `core` | Reglas en Java puro: horarios, cuándo cargar, orden de las fotos | Solo Java. Nada de `android.*` |
| `app` | Lo que toca Android, en las carpetas de abajo | `core` y Android |

| Carpeta de `app` | Responsable de |
|---|---|
| `photos` | Encontrar y cargar fotos |
| `power` | Pantalla, alarmas y batería |
| `charger` | Hablar con el DOMO |
| `ui` | Pantallas y configuración |

`photos`, `power`, `charger` y `ui` no se importan entre sí. Las une una clase de arranque, en la raíz del paquete de `app`.

- Las decisiones van en `core` y reciben la hora y el nivel de batería como datos, así se prueban sin esperar ni usar la tablet.
- Máximo 300 líneas por archivo y sin importaciones circulares.
- `ArchitectureTest`, en `core`, hace cumplir todo esto. Si falla, mover el código a su lugar. La regla cambia solo si el
  usuario acepta cambiar el diseño.
- `LimitsTest`, en `app`, controla las dependencias y los permisos de Android. La lista de los aceptados está en el test, y
  sumar uno lo decide el usuario.
- Sin capas de más: una interfaz solo cuando hay dos implementaciones o un test la necesita.

## Android 4.0.4

- `minSdk 15`, en Java. Sin Kotlin, sin AndroidX.
- No existen `java.time`, streams, TLS 1.2 ni AES-GCM. Vale también para `core`.
- La memoria es poca: cada foto se reduce al tamaño de la pantalla al cargarla.

## Para compilar

- Un JDK 17 instalado. Gradle lo encuentra solo aunque arranque con un Java más nuevo: no hace falta `JAVA_HOME`.
- El SDK de Android con `platforms;android-35`, `build-tools;35.0.0` y `platform-tools`, que trae `adb`. La
  compilación no descarga lo que falte.
- `local.properties` en la raíz, con la ruta del SDK en `sdk.dir`. No va en git.
- Con horas de prueba, en minutos del día: `./gradlew assembleDebug -Pxoom.start=640 -Pxoom.end=648` va de 10:40 a 10:48. Es solo
  para probar: con esas horas `check` falla. Al terminar, instalar la versión normal y abrirla.

## Cambios

Lo que hace la app está en `openspec/specs/`. Todo cambio pasa por el flujo de la skill `xoom-flow`:

1. `xoom-planner` escribe la propuesta en `openspec/changes/<nombre>/` y AGY la audita.
2. El usuario la aprueba antes de escribir código.
3. Por cada tarea: código, después sus tests, controles y auditoría. Una tarea es un commit. Los tests los escribe otro
   agente a partir de la spec, no del código.
4. `xoom-device-checker` prueba en la tablet lo que solo se ve ahí.
5. El usuario aprueba y se archiva. El merge y el push los hace el usuario.

Un arreglo que recupera lo que una spec ya dice usa el carril `fix`. Correr `openspec` con `OPENSPEC_TELEMETRY=0`, y nunca
`openspec feedback`. El cableado de 220 V queda fuera del flujo: lo valida una persona.

Orden previsto: `base-proyecto` (hecho), `carrusel-fotos` (hecho), `horario-pantalla` (hecho), `configuracion`,
`registro-bateria`, `control-carga`. El último depende de que el DOMO use el protocolo Tuya 3.3 o 3.4.

## Estilo y controles

- Specs, documentación y textos de la app en español. Código, comentarios y commits en inglés.
- Preferir menos código, sin opciones que nadie pidió. Los comentarios dicen por qué.
- `./gradlew check` corre todo y tiene que pasar antes de cada commit.
- Un solo test: `./gradlew :core:test --tests '*NombreTest'`, o `:app:testDebugUnitTest` para los de `app`.

## Commits

[Conventional Commits](https://www.conventionalcommits.org) en inglés, uno por tarea. Sin nombres personales, direcciones, IP
ni rutas de una computadora.
