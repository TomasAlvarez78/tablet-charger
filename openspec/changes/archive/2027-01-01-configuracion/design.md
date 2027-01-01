# Design

## Context

El motivo está en `proposal.md`. Lo que condiciona el diseño:

- `photos`, `power` y `ui` no se importan entre sí. Lo que una le pasa a otra es un dato de `core`, y las une la raíz.
- Los tests corren en la computadora, sin Android: lo que se decide va en `core` o recibe sus datos desde afuera.
- `MainActivity` ya tiene 196 líneas de las 300 permitidas.

Las referencias son al código de Android 4.0.4, `frameworks/base`, tag `android-4.0.4_r1.1`. Motorola pudo cambiar algo, así que lo que
se ve lo confirma la tablet.

**Orden con `horario-pantalla`.** Este cambio parte de su código y modifica su spec, que todavía no está en `openspec/specs/`. Los textos
de acá son los que valen una vez archivado aquel, así que se archiva primero, y antes de archivar este se vuelve a validar. Hasta
entonces `openspec validate` da un aviso que lo recuerda, no un error. Si aquel cambio se corrige, esta rama toma la corrección y sus
textos se revisan. Los escenarios "Antes de las 8" y "Desde las 8" conservan el nombre porque OpenSpec no deja quitar escenarios.

## Goals / Non-Goals

**Goals:**
- `FrameSchedule` sigue siendo el único lugar que decide, ahora con los valores guardados.
- Un cambio vale en el momento, con la app abierta o cerrada.

**Non-Goals:**
- Otras opciones, ni código preparado para ellas.
- Recordar que la configuración estaba abierta.

## Decisions

### Qué va en cada lugar

| Clase | Lugar | Qué hace |
|---|---|---|
| `PhotoHours` | `core` | Suma la regla de qué horas valen: 0 ≤ inicio < fin < 1440, en minutos del día |
| `FrameSettings` (nueva) | `core` | Los valores elegidos, sin cambios posibles: activado, inicio, fin y carpeta. Tiene los iniciales, se arma con un `Map` de lo guardado y da una copia con un valor cambiado. Con horas que no valen, da los mismos valores |
| `FolderCount` (nueva) | `core` | Ruta de una carpeta, su cantidad de fotos y cómo se lee |
| `FolderFinder` (nueva) | `photos` | Busca carpetas con fotos y las cuenta |
| `ScreenPower` | `power` | Suma cancelar la alarma |
| `SettingsStore` (nueva) | `ui` | Lee y guarda `FrameSettings` en `SharedPreferences` |
| `PhotoScreen` | `ui` | Suma el engranaje y su tiempo |
| `SettingsScreen` y `FolderList` (nuevas) | `ui` | La configuración: interruptor y horas de un lado, y la lista de carpetas del otro. Avisan qué se tocó; no guardan ni deciden |
| `FrameSchedule` | raíz | Recibe un `FrameSettings`. Desactivado, nunca es hora de fotos y cancela la alarma |
| `CarouselRunner` (nueva) | raíz | Sale de `MainActivity`: la búsqueda fuera del hilo de la pantalla, los 30 segundos y el mensaje, para una carpeta |
| `FolderSearch` (nueva) | raíz | Corre `FolderFinder` fuera del hilo de la pantalla |
| `MainActivity` | raíz | Ventana, barra, qué se ve (fotos o configuración) y el minuto sin uso |
| `StartReceiver` | raíz | Igual que hoy, con los valores guardados |

`MainActivity` queda en unas 200 líneas. `ui` guarda los valores porque `AGENTS.md` le da la configuración. Se descarta una carpeta nueva,
que cambiaría la arquitectura.

### Desactivado

Entra solo en `FrameSchedule`. Con eso alcanza para todo lo que pregunta ahí:

| Quién | Qué pasa desactivado |
|---|---|
| Alarma | Se cancela al desactivar, y no se programa otra |
| `StartReceiver`: alarma vieja, reinicio, cambio de hora | Pide programar, que no programa nada, y no abre la app porque no es hora de fotos |
| Pantalla encendida | Se suelta en el momento, y el control de cada minuto no la vuelve a tomar |
| Carrusel | `MainActivity` abre la configuración en lugar de arrancarlo |

Al cambiar el interruptor o las horas, `MainActivity` guarda, vuelve a programar la alarma y toma o suelta la pantalla. Son los mismos dos
pasos que ya hace en `onStart`.

### Valores guardados

`SharedPreferences` no pide permiso ni dependencias, sobrevive a un reinicio y a `adb install -r`, y guarda una copia mientras escribe
(`SharedPreferencesImpl`, `mBackupFile`). Si el archivo está dañado, Android lo da por vacío (`loadFromDiskLocked`), y valen los iniciales.
Se lee entero con `getAll()` y `FrameSettings` controla el tipo de cada valor: así la regla se prueba sin Android. Las dos horas se
toman juntas: si una falta o no valen, se usan las dos iniciales. Se escribe con `apply()`, que no frena la pantalla.

La carpeta se guarda como ruta dentro del almacenamiento (`DCIM/MarcoFotos`). Si ya no existe, se conserva: puede ser un almacenamiento
que todavía no está disponible después de reiniciar.

### Sin horas de prueba al compilar

Se quitan `xoom.start`, `xoom.end` y `BuildConfig`. Las iniciales, 480 y 1380, pasan a `FrameSettings`. Se descarta dejarlas como valor
inicial de una versión de prueba: lo guardado en la tablet les ganaría, y la prueba usaría otras horas sin avisar. Con horas elegibles ya
no hacen falta.

### La configuración es una vista de `MainActivity`

Se agrega encima de `PhotoScreen` al abrir y se quita al cerrar, así siempre arranca con los valores guardados. Se descarta otra
`Activity`: la alarma abre `MainActivity`, que es `singleTask`, y cerraría la que tuviera encima; además habría dos ventanas que
mantienen la pantalla.

| Momento | Qué pasa |
|---|---|
| Se abre | El carrusel se detiene y abandona la búsqueda en curso, como en `onStop` |
| Se cierra | El carrusel sigue con una foto nueva. La anterior se ve mientras carga, salvo que haya cambiado la carpeta: entonces queda negro |
| Un minuto sin uso | Cada toque o tecla vuelve a contar (`Activity.onUserInteraction`). Solo cuenta si está activado |
| Botón de volver | Activado, cierra la configuración. Desactivado, sale de la app, como en cualquier otra |
| `onStop` (pantalla apagada, botón de inicio) | Se cierra. `onStart` decide de nuevo qué mostrar |
| Hora de inicio o de fin | La alarma encuentra la app adelante y no cambia lo que se ve. El control de cada minuto toma o suelta la pantalla |

Usa el tema `Theme_Holo` solo para esa vista. Todo sale de Android 4.0.4: `Switch` (API 14), `TimePicker` y `ListView`.

### Las horas

Dos `TimePicker` de 24 horas dentro de la vista. Cada movimiento que da un horario válido se guarda en el momento; si no, aparece el aviso
y no se guarda nada. Se descartan los diálogos, porque sus toques no llegan a `onUserInteraction` y la configuración se cerraría por
detrás. Los `TimePicker` no reciben el foco, para que no aparezca el teclado. Empiezan a avisar después de cargar los dos valores:
`setCurrentHour` ya avisa, y guardaría una hora a medias.

### La lista de carpetas

Se busca desde la raíz del almacenamiento (`Environment.getExternalStorageDirectory`), hasta tres niveles, sin carpetas ocultas ni
`Android`. Lo que está suelto en la raíz no se ofrece. Una foto es un archivo no oculto con extensión `jpg`, `jpeg`, `png`, `gif`, `bmp`
o `webp`. No se abre ningún archivo: abrir solo el tamaño de cada foto tardaría demasiado con miles. El carrusel no cambia y sigue
probando todos los archivos de su carpeta.

Corre al abrir la configuración, en un `AsyncTask`; mientras tanto se lee "Buscando carpetas…". Android corre de a uno los de una app
(`AsyncTask.sDefaultExecutor`), así que al cerrar se abandona y corta en la carpeta siguiente, para no demorar la foto.

Se descarta preguntarle a la galería de Android (`MediaStore`): no ve lo que se copió por `adb` hasta que lo indexa, y daría cantidades
distintas a las del carrusel.

**No hace falta ningún permiso.** El de leer el almacenamiento no existe en 4.0.4: no está en `core/res/AndroidManifest.xml`. El
almacenamiento da lectura a todos (`system/core/sdcard/sdcard.c`, modos 0775 y 0664), y la app ya lee así su carpeta. El de escribir sigue
sin pedirse.

### El engranaje y la barra de abajo

Arriba a la derecha: la barra de Android está abajo, y en la Xoom no hay nada que se despliegue desde arriba. Mide 96 x 96 dp, unos 15 mm,
con un círculo oscuro semitransparente detrás para que se distinga sobre cualquier foto. Su tiempo usa un aviso propio, separado del de las fotos.

Se dibuja como vector en `res/drawable`, y la compilación lo convierte en PNG, porque Android 4.0.4 no abre vectores. Los dibujos de
Android no sirven: `ic_menu_preferences` en 4.0.4 es una llave.

**Hay que dejar de pedir `SYSTEM_UI_FLAG_HIDE_NAVIGATION`.** Con ese pedido activo, Android pone una ventana invisible que se queda con el
primer toque y no se lo pasa a la app (`PhoneWindowManager.beginLayoutLw`, `mHideNavFakeWindow`, `mHideNavInputHandler`). Lo hace aunque
en una tablet la barra no se pueda ocultar, y el engranaje necesitaría dos toques. Queda solo `SYSTEM_UI_FLAG_LOW_PROFILE`, que es el que la
atenúa. Con él, tocar la foto no cambia la barra. Solo la enciende tocar la propia barra (`TabletStatusBar`, `mShadow`), como hoy.

Al abrir la configuración la barra se deja de atenuar, para que se vea el botón de volver, y al cerrarla se vuelve a atenuar.

### Prueba en la tablet

- Antes de empezar se anotan los valores de la configuración, y al final se dejan igual.
- `input` no tiene toques en 4.0.4 (`Input.java`: solo `text` y `keyevent`). Se usa un guion de `monkey` con `Tap` y `-p xoom.frame`, nunca
  toques al azar. El guion es un archivo propio en `/data/local/tmp`, que se borra al final. Si no anda, los toques los hace el usuario.
- Las horas se eligen unos minutos después de la actual. Entre prueba y prueba no hace falta instalar.
- El informe no lleva nombres de carpetas ni de fotos, salvo `DCIM/MarcoFotos` y la de prueba.
- Con permiso: una carpeta de prueba, con nombre `xoom-test-…` y dos imágenes generadas. Antes se comprueba que no exista otra igual, y se
  borra por su nombre completo. El reinicio, con su permiso aparte, va al final.

## Risks / Trade-offs

- [Con muchas carpetas la lista puede tardar] → Tres niveles, sin abrir archivos y fuera del hilo de la pantalla.
- [Al girar las horas, un valor de paso puede quedar vigente un instante] → Alguien está tocando la pantalla, así que no se apaga, y el
  valor siguiente lo reemplaza.
- [Motorola pudo cambiar cómo reacciona la barra] → Un solo toque tiene que mostrar el engranaje: se prueba en la tablet.
- [Si se daña el archivo guardado, un portarretratos desactivado vuelve a funcionar] → Android guarda una copia al escribir; se acepta.
- [La prueba de `horario-pantalla` puede obligar a corregir código que acá cambia] → Se corrige allá, y esta rama lo toma antes de seguir.
