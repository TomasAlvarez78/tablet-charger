# Proposal

## Why

La app se instala y abre, pero solo muestra su nombre. Mostrar las fotos que el usuario eligió es el uso principal del
portarretratos.

## What Changes

- Al abrir la app, a los pocos segundos empieza el carrusel con las fotos de `/mnt/sdcard/DCIM/MarcoFotos`.
- Cada foto se ve 30 segundos, entera, derecha y con bordes negros. El orden es al azar, sin repetir hasta mostrarlas todas.
- Si se suman o sacan fotos, el carrusel lo nota solo. Lo que no se puede mostrar se saltea, y si no hay nada para mostrar se
  ve un mensaje. En ningún caso se cierra la app.
- La pantalla queda encendida mientras la app está a la vista.

**Queda afuera:** prender y apagar la pantalla según la hora, y la barra de abajo que queda encendida al desbloquear (son de
`horario-pantalla`); pantalla de configuración, controles para pasar fotos, efectos entre fotos, videos y subcarpetas.

**"Lo que nunca debe hacer":** no toca nada. Las fotos solo se leen, y sus nombres no van a git ni a los logs. No suma
dependencias ni permisos.

## Capabilities

### New Capabilities

- `carrusel-fotos`: qué fotos se muestran, en qué orden, cuánto tiempo y cómo se ven.

### Modified Capabilities

- `app-instalable`: la pantalla de inicio ya no es "sin otras funciones", porque da paso al carrusel; y la pantalla completa
  vale también para las fotos.

## Impact

Código nuevo en `core` y en `photos` y `ui` de `app`. La entrada de la app pasa de `ui` a la raíz del paquete. En la
documentación cambian el estado en `AGENTS.md` y la carpeta de fotos en `docs/guia.md`.

### Permisos: no hace falta ninguno

| Qué | Dónde se verificó |
|---|---|
| Leer la carpeta | El permiso para leer (`READ_EXTERNAL_STORAGE`) existe desde API 16 y se exige desde API 19, según la documentación de Android y los datos del SDK. La Xoom es API 15, y los permisos que define Android 4.0.4 no lo incluyen |
| Mantener la pantalla encendida | La documentación de Android lo resuelve con una opción de la ventana (`FLAG_KEEP_SCREEN_ON`), sin permiso |

Para escribir en esa carpeta sí hace falta un permiso, y la app no lo pide. `LimitsTest` sigue sin aceptar ninguno.

### Sin confirmar

| Qué no se sabe | Cómo se comprueba | Si falla |
|---|---|---|
| Si la Xoom puede abrir las 10 fotos, también la de 7,8 MB | En la tablet: se ven 10 distintas en una ronda | La app saltea la que no puede. Se informa y decide el usuario |
| Cuánto tarda en cargar la foto más pesada. Ese tiempo se suma a los 30 segundos de la anterior | En la tablet: el cambio llega entre 30 y 35 segundos | Se corrige antes de aprobar el merge |

### Qué acepta el usuario al aprobar

- **La pantalla no se apaga sola.** Hasta que exista `horario-pantalla`, queda encendida mientras la app está a la vista,
  también de noche, y gasta batería. Para apagarla: el botón de encendido, o salir de la app y esperar.
- **Sin fotos:** se ve "No hay fotos para mostrar en DCIM/MarcoFotos", y se vuelve a probar cada 30 segundos. Es el mismo
  mensaje si la carpeta falta, está vacía, no se puede leer o no tiene ninguna foto que se pueda abrir.
- **Archivos dañados o que no son fotos:** se saltean sin aviso. Una foto cortada que Android puede abrir en parte se ve así.
- **Cambios en la carpeta:** se lee antes de cada foto. Una foto nueva entra en la ronda en curso.
- **Entre rondas:** la primera de una ronda no repite la última de la anterior. Si hay una sola foto, queda fija.
- **Fotos chicas:** se agrandan hasta tocar dos bordes opuestos de la pantalla.
- **Al salir y volver** sigue la misma ronda. Si Android cierra la app, empieza otra.
- **Prueba en la tablet:** se copian a la carpeta tres archivos de prueba, con nombres propios, y se borran solo esos al
  terminar. Las fotos no se tocan.

### Qué más tiene que decidir el usuario

Ver el mensaje sin fotos en la tablet exige que la carpeta no esté por unos 2 minutos: cambiarle el nombre y volver a ponérselo.
Eso es mover las fotos, y `AGENTS.md` lo prohíbe. Aprobar esta propuesta **no** lo autoriza. Sin un permiso aparte, eso queda
comprobado solo con tests en la computadora, y el informe de la tablet dice que no se vio.
