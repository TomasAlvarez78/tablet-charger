# Design

## Context

El motivo está en `proposal.md`. Lo que condiciona el diseño:

- `photos`, `power`, `charger` y `ui` no se importan entre sí: se pasan datos de `core` y los une la raíz.
- Los tests corren en la computadora, sin Android. Lo que se decide va en `core`, con la hora y el nivel como datos.
- `StartReceiver` enciende la pantalla y abre la app con cualquier aviso que no sea un cambio de hora, si es hora de fotos.
- `MainActivity` tiene 212 líneas de las 300 permitidas, y ya escucha el comienzo de cada minuto mientras está a la vista.

Las referencias son al código de Android 4.0.4, `frameworks/base`, tag `android-4.0.4_r1.1`. Motorola pudo cambiar algo.

## Goals / Non-Goals

**Goals:**
- Que anotar no cambie nada de la pantalla, del horario ni del sueño de la tablet.
- Que un dato dudoso se descarte, en lugar de corregirlo.

**Non-Goals:**
- Código preparado para `control-carga`.
- Anotar mientras la tablet duerme.

## Decisions

### Qué se puede saber sin permisos

| Aviso | Con la app cerrada | Qué se hace |
|---|---|---|
| `ACTION_BATTERY_CHANGED` | No llega: `BatteryService.sendIntent` lo manda con `FLAG_RECEIVER_REGISTERED_ONLY` | Android guarda el último. Se lee con `registerReceiver(null, …)`, sin quedarse escuchando |
| `ACTION_POWER_CONNECTED` y `ACTION_POWER_DISCONNECTED` | Llegan: `processValues` los manda aparte para eso | Se piden en el manifiesto |
| `ACTION_BATTERY_LOW` y `ACTION_BATTERY_OKAY` | Llegan | No hacen falta |

**No hace falta ningún permiso.** Ninguno de estos avisos pide uno para recibirlo. `BATTERY_STATS` es para las estadísticas internas de
Android, que no se usan. El espacio privado de la app tampoco pide. `LimitsTest` queda igual, y lo comprueba.

Dos cuidados:

- Dentro de un receptor del manifiesto hay que leer con `getApplicationContext()`. El contexto que recibe `onReceive` falla en 4.0.4 también
  con un receptor nulo (`ReceiverRestrictedContext.registerReceiver`, en `ContextImpl.java`).
- El dato ya es el nuevo cuando llega el aviso: `processValues` llama a `sendIntent` antes de avisar del cargador.

"Con cargador" es `EXTRA_PLUGGED` igual a `BATTERY_PLUGGED_AC`. Con el USB ya enchufado, conectar el cargador no da aviso, porque
`processValues` solo avisa al pasar de nada a algo. En uso lo recoge el próximo cuarto de hora. En la prueba, el USB se desenchufa antes.

### El cargador y la pantalla

- **Receptor propio, `ChargerReceiver`.** En `StartReceiver`, el aviso encendería la pantalla de día. El nuevo solo anota: no toma un
  `WakeLock`, no abre nada y no toca la alarma.
- **Android prende la pantalla al conectar el cargador**, sin la app: `PowerManagerService.BatteryReceiver` llama a
  `forceUserActivityLocked` si antes no había energía. Al desconectar solo alarga el tiempo si ya estaba prendida
  (`config_unplugTurnsOnScreen` es `false`). Si la app estaba adelante, se ven las fotos, como ya dice "Fotos de noche".
- **Ningún aviso garantiza que la tablet siga despierta.** El código de 4.0.4 no toma un `WakeLock` para entregarlos. Si el procesador se
  despierta al cambiar la energía depende de Motorola. Lo peor es una anotación tardía. Se descarta mantenerla despierta: no lo vale.

### Qué va en cada lugar

| Clase | Lugar | Qué hace |
|---|---|---|
| `BatteryRecord` (nueva) | `core` | Una anotación, sin cambios posibles: los datos, su línea de texto y su lectura. Dice si toca anotar a esa hora y si ya pasó los 30 días |
| `BatteryReport` (nueva) | `core` | De una lista de anotaciones, los tres promedios y los textos de la sección |
| `BatteryReader` (nueva) | `power` | Lee el último `ACTION_BATTERY_CHANGED` y arma un `BatteryRecord`. Sin dato, no da ninguno |
| `BatteryFile` (nueva) | `power` | Agrega, lee y recorta el archivo que recibe. Es Java puro, así se prueba en la computadora |
| `BatteryPanel` (nueva) | `ui` | La sección "Batería". Solo muestra los textos de `BatteryReport` |
| `BatteryLog` (nueva) | raíz | Une lector, archivo y configuración. Desactivado, no anota. Recuerda si la app está a la vista |
| `ChargerReceiver` (nueva) | raíz | Anota con el aviso del cargador |
| `MainActivity` | raíz | Anota en `onStart`, en `onStop` y en el aviso de cada minuto, si toca. Al activar el interruptor, también |
| `SettingsScreen` | `ui` | Suma `BatteryPanel` debajo de las horas |

"A la vista" es un dato `static` de `BatteryLog`, que cambian `onStart` y `onStop`. Si Android cierra el proceso vuelve a falso, que es lo
correcto. Se descarta copiarlo de la última anotación: quedaría mal después de un cierre sin `onStop`.

Los cuartos de hora salen del reloj y no de la última anotación. No hay nada que recordar, y un aviso del cargador no los corre.

### El archivo

`battery.txt`, en `getFilesDir()`. Una línea por anotación, con números separados por `;` y un `;` final: momento en UTC, tiempo desde que
arrancó la tablet, porcentaje, cargador, a la vista, décimas de grado y milivoltios.

- **Se agrega al final**, y cada anotación empieza con un salto de línea. Así una cortada no arruina la siguiente. El `;` final descubre un
  último número cortado, que si no parecería sano.
- **Se recorta una vez por cada `onStart`**, antes de anotar, y solo si hay algo viejo: se escribe otro archivo al lado y se le cambia el
  nombre. Si falla, queda el anterior.
- **Un error al leer o escribir no cierra la app**: esa anotación se pierde y las fotos siguen. No va nada al log.
- Son unas 70 anotaciones por día: unas 2.100 y menos de 120 KB en 30 días. Todo corre en el hilo principal, así `MainActivity` y el receptor
  no se pisan. Se descartan SQLite, que no se puede probar en la computadora sin sumar dependencias, y `SharedPreferences`, que reescribe todo.

### Los promedios

Se miran las anotaciones de a dos seguidas, en el orden del archivo. El caso lo da la primera:

| Caso | La primera dice |
|---|---|
| En uso | A la vista, sin cargador |
| Al cargar, en uso | A la vista, con cargador |
| Dormida o fuera de la app | No a la vista, sin cargador |

Con cargador y fuera de la vista no entra en ninguno. Un par se descarta, y corta el tramo, si pasa algo de esto:

- **Los dos relojes no coinciden.** El tiempo por la hora y el tiempo desde el arranque difieren más de un minuto, o alguno no avanza. Con
  esta sola regla quedan afuera los cambios de hora y los reinicios. La zona horaria no influye, porque el momento se guarda en UTC.
- **En uso pasaron más de 20 minutos.** Falta una anotación: la app estuvo desactivada o se cerró de golpe.
- **Alguna de las dos está en 100 %.** Ahí el porcentaje se queda quieto aunque la batería cambie.

Los pares seguidos del mismo caso forman un tramo. Cuentan los de 30 minutos o más, y se divide la suma de los cambios por la suma de las
horas. Se descarta promediar los promedios: un tramo corto pesaría igual que uno largo.

Por qué 30 minutos y 2 horas: el porcentaje viene de a 1, así que cada tramo puede errar hasta 1 %. En 2 minutos eso serían 30 % por hora.
Las cargas de Smart Life duran 45 minutos, así que entran enteras, y el promedio aparece con la tercera.

### La sección

Va debajo de las horas, en la misma columna, y se desliza. En horizontal quedan unos 370 dp de alto. Se lee el archivo al abrir la
configuración y no cambia mientras está abierta. Se descarta una pantalla aparte: sumaría un botón y otra forma de volver.

### Prueba en la tablet: una sesión de unos 15 minutos

El usuario está al lado. Conviene empezar apenas pasado un cuarto de hora. Con la app instalada se puede leer el registro:
`adb shell run-as xoom.frame cat files/battery.txt`.

1. Anotar las horas y el interruptor. Instalar, abrir, salir con el botón de inicio y volver a abrir. Comparar con `dumpsys battery`, y mirar
   `dumpsys alarm`.
2. Abrir la configuración y mirar la sección "Batería".
3. El usuario desenchufa el USB y el cargador, conecta el cargador un minuto con las fotos a la vista y lo desconecta.
4. En la configuración se elige un horario que no incluya la hora actual. El usuario apaga la pantalla con el botón, conecta el cargador, la
   vuelve a apagar si se prendió, desconecta el cargador y mira que siga apagada. Enchufa el USB, y se miran `dumpsys power` y el registro.
5. Volver al horario original. Desactivar, salir, volver a abrir, mirar que no haya anotaciones nuevas, y activar.
6. Dejar las fotos a la vista hasta el cuarto de hora siguiente. Es la única espera.
7. Dejar la configuración como estaba. El registro queda.

No se espera a que la pantalla se apague sola: `dumpsys power` ya muestra si la app la mantiene. Si la hora actual está fuera del horario del
usuario, para los pasos 3 y 6 se elige uno que la incluya.

## Risks / Trade-offs

- [Desactivar y activar en menos de 20 minutos deja ese rato como en uso] → Es poco y la app suele estar a la vista. Se acepta.
- [Usar otra aplicación cuenta como "Dormida o fuera de la app"] → El nombre lo dice. En un portarretratos es raro.
- [Con "Forzar detención" la app no se entera del cargador hasta que se abre] → Se acepta: es una acción a mano en los ajustes de Android.
- [La fecha se adelanta por error y el recorte borra lo que no debía] → Se acepta. Si se atrasa, no se borra nada.
- [Leer 30 días puede demorar la configuración] → Se estima menos de un segundo. En la prueba hay pocas anotaciones, así que no se verá.
- [En vertical queda menos lugar para las carpetas] → La sección no es más ancha que las dos horas, y una anotación larga usa dos líneas.
