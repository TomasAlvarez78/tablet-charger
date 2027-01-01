# Proposal

## Why

Hoy la carpeta y las horas están fijas en la app, y la única forma de frenarla es "Forzar detención" en los ajustes de Android. El
usuario quiere cambiar todo eso desde el portarretratos, sin que la configuración moleste mientras se ven las fotos.

## What Changes

- **Engranaje:** al tocar la pantalla aparece en una esquina y se va solo. Las fotos siguen pasando.
- **Configuración:** se abre al tocar el engranaje. Se cierra con el botón de volver, o sola después de un minuto sin uso.
- **Activar o desactivar:** desactivado, no muestra fotos, no mantiene la pantalla encendida y no se enciende a la hora de inicio, ni
  siquiera después de un reinicio, hasta que alguien lo active.
- **Horas de inicio y de fin:** se eligen ahí. No se acepta un fin anterior al inicio. Arrancan en 8:00 y 23:00.
- **Carpeta:** se elige de una lista con la cantidad de fotos de cada una. Arranca en `DCIM/MarcoFotos`.
- **Se quitan las horas de prueba al compilar** (`-Pxoom.start` y `-Pxoom.end`): para probar se cambian las horas en la configuración.

**Queda afuera:** el mínimo y el máximo de carga, que van con `control-carga`, sin código preparado para ellos; horarios que crucen la
medianoche o distintos según el día; fotos de la tarjeta de memoria; crear, mover o borrar carpetas o fotos.

**"Lo que nunca debe hacer":** no toca nada. Sin internet, permisos ni dependencias nuevas, y las fotos solo se leen.

## Capabilities

### New Capabilities

- `configuracion`: cómo se llega a la configuración, qué se puede elegir y qué pasa con el portarretratos desactivado.

### Modified Capabilities

- `horario-pantalla`: las horas son las elegidas y todo depende de que esté activado. Cambian "Hora de fotos", "Próximo encendido",
  "Fotos de noche" y "Reinicio de la tablet"; "Encendido a las 8" y "Apagado a las 23" cambian también de nombre.
- `carrusel-fotos`: cambian "Carpeta de fotos", "Solo lectura", "Sin fotos para mostrar", "Pantalla encendida" y "Salir y volver".
- `app-instalable`: cambia "Pantalla de inicio", porque desactivada abre en la configuración.

## Impact

Código nuevo en `core`, `photos`, `ui` y la raíz de `app`; cambian `FrameSchedule`, `StartReceiver`, `MainActivity`, `ScreenPower`,
`PhotoScreen` y `app/build.gradle`. En la documentación, `AGENTS.md` y `docs/guia.md`, donde desactivar reemplaza a "Forzar detención".

Parte de `horario-pantalla`, que se archiva primero. Si su prueba en la tablet obliga a corregir algo, este cambio se actualiza.

### Decisiones del usuario

Aprobar la propuesta acepta las recomendaciones, salvo que el usuario diga otra cosa.

| # | Qué falta confirmar | Recomendación |
|---|---|---|
| 1 | Cuánto se ve el engranaje | 5 segundos desde el último toque |
| 2 | Si las horas se eligen con minutos | Sí, de a un minuto, entre 0:00 y 23:59 |
| 3 | Qué pasa si el fin es igual o anterior al inicio | No se acepta ninguno de los dos. Se avisa ahí mismo y sigue valiendo el último horario válido |
| 4 | Cuándo vale un cambio | Enseguida, sin botón de guardar ni reiniciar la app |
| 5 | Qué carpetas aparecen | Las del almacenamiento de la tablet, hasta tres niveles (`Pictures/Viajes/2026`), que tengan alguna foto. Siempre aparece la elegida, aunque tenga 0. No aparecen las ocultas ni `Android`, que es de las aplicaciones |
| 6 | Qué se ve al desactivarlo, si no hay fotos a las que volver | La configuración queda abierta, sin cerrarse al minuto, y la tablet apaga la pantalla con su tiempo de siempre, 5 minutos |

### Qué acepta el usuario al aprobar

- **Con la configuración abierta las fotos esperan**, porque no se ven. Al cerrarla siguen con una foto nueva.
- **La cantidad de fotos se cuenta por el nombre** (`.jpg`, `.png` y otros), sin abrirlas. Una foto dañada se cuenta, pero no se muestra.
- **Solo cuentan las fotos sueltas de cada carpeta**, no las de sus subcarpetas, igual que en el carrusel.
- **Si la carpeta elegida desaparece**, la app lo avisa y la sigue buscando. No cambia sola a otra.
- **Si los valores guardados se dañan**, vuelven los iniciales: activado, 8:00 a 23:00 y `DCIM/MarcoFotos`. Lo mismo al desinstalar.
- **Si se apaga la pantalla o se sale con la configuración abierta**, al volver se ven las fotos.
- **A la hora de inicio o de fin con la configuración abierta**, no se cierra: el horario se cumple por detrás.
- **Cualquiera que toque la pantalla puede cambiarla:** no hay clave.

### Decisión del usuario: prueba en la tablet

Se instala una sola versión, la normal. Las horas, la carpeta y el interruptor se cambian en la app y al final se dejan como estaban.

| Qué | Lo autoriza |
|---|---|
| Instalar sobre la app, cambiar su configuración y simular toques solo dentro de ella. Cerca de una hora | Aprobar esta propuesta |
| Pedirle al usuario que toque y mire lo que no se puede simular o ver desde la computadora | Aprobar esta propuesta |
| Crear una carpeta de prueba con imágenes generadas, elegirla, cambiarle el nombre y borrarla. No se tocan las fotos del usuario | **Un permiso aparte.** Sin él, solo se elige otra carpeta que ya exista, y el aviso de carpeta perdida queda sin ver |
| Reiniciar la tablet una vez, desactivada | **Un permiso aparte.** Sin él, queda sin probar y el informe lo dice |
