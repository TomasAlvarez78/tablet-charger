# Design

## Context

El motivo está en `proposal.md`. Lo que condiciona el diseño:

- Los tests corren en la computadora. Lo que se decide va en `core` y recibe la hora como dato, con `Calendar`: no hay `java.time`.
- `power` no puede importar `ui`, `photos` ni la raíz.
- Cuando se apaga la pantalla, Android 4.0.4 llama a `onStop` de la app que está adelante (`ActivityStack.checkReadyForSleepLocked`,
  `ActivityThread.handleSleeping`). El carrusel ya se detiene ahí, así que de noche no trabaja. No hay que agregar nada.

Las referencias son al código de Android 4.0.4, `frameworks/base`, tag `android-4.0.4_r1.1`.

## Goals / Non-Goals

**Goals:**
- Un solo lugar decide si es hora de fotos y si se programa el próximo encendido.
- Que apagar no dependa de que cambie una foto.

**Non-Goals:**
- Código preparado para la configuración, ni horarios que crucen la medianoche.
- Apagar la pantalla desde la app: pide permisos de administrador.

## Decisions

### Qué va en cada lugar

| Clase | Lugar | Qué hace |
|---|---|---|
| `PhotoHours` | `core` | Con los minutos del día en que empieza y termina, dice si una hora es de fotos y cuándo es el próximo inicio |
| `FrameSchedule` | raíz | **El único lugar que decide.** Tiene el `PhotoHours` de la app, responde si es hora de fotos y programa el próximo encendido |
| `ScreenPower` | `power` | Mantiene o suelta la pantalla de una ventana, la enciende, y programa una alarma para la clase que le pasan |
| `StartReceiver` | raíz | Recibe la alarma, el reinicio y los cambios de hora o de zona |
| `MainActivity` | raíz | Pregunta a `FrameSchedule` y aplica la respuesta a su ventana |

Nadie más compara horas ni llama a la alarma. Cuando exista `configuracion`, "desactivado" se agrega solo en `FrameSchedule`: no es
hora de fotos y no se programa nada.

### Las horas

Es hora de fotos desde las 8:00:00 inclusive hasta las 23:00:00 sin incluirlas, en la hora local de la tablet. El próximo inicio es
el primer 8:00 estrictamente posterior: a las 8:00 en punto ya es el de mañana. Así la alarma que suena a las 8 programa la
siguiente, y no se repite.

### Encender: `WAKE_LOCK` y no solo opciones de la ventana

La alarma (`RTC_WAKEUP`, que no pide permiso) llega a `StartReceiver`. Programa la siguiente y, si es hora de fotos, toma un
`WakeLock` de pantalla que la enciende y abre `MainActivity`. Lo suelta solo a los 10 segundos; para entonces la mantiene la ventana.

Se descarta la opción sin permiso, una alarma que abre la pantalla con `FLAG_TURN_SCREEN_ON`, por dos motivos:

1. **No enciende en el caso normal.** Android solo la tiene en cuenta cuando la ventana pasa de oculta a visible
   (`WindowManagerService.relayoutWindow`, `displayed`). Si la app estaba adelante al apagarse la pantalla, Android la detiene pero deja su
   ventana como visible (`ActivityStack.stopActivityLocked`, `r.visible`), y a las 8 no hay cambio. Rodearlo exige otra pantalla solo
   para encender, que es más código y más frágil.
2. **La tablet puede volver a dormirse antes.** El servicio de alarmas la mantiene despierta hasta que termina `onReceive`, pero si la
   alarma abre una pantalla la suelta apenas pide abrirla (`PendingIntentRecord.sendInner`). El seguro que cubre la apertura no se toma
   si el sistema está dormido (`ActivityStack.startPausingLocked`).

Con el `WakeLock` tomado dentro de `onReceive` no hay hueco. Se descarta uno que no encienda y solo evite dormir: pide el mismo permiso
y deja el problema 1.

`MainActivity` pasa a `launchMode="singleTask"`. Sin eso, abrirla desde la alarma y desde la lista de aplicaciones puede crear dos.

### Bloqueo

La ventana lleva `FLAG_DISMISS_KEYGUARD`: con un bloqueo sin clave, Android lo saca cuando la ventana está adelante
(`PhoneWindowManager.finishAnimationLw`). No pide permiso. Se descarta `FLAG_SHOW_WHEN_LOCKED`, que solo lo tapa: al salir de la app
aparecería, y mientras tanto sigue activo.

### Soltar la pantalla a las 23

Mientras está a la vista, `MainActivity` escucha `ACTION_TIME_TICK`, que Android manda al empezar cada minuto, y pone o saca
`FLAG_KEEP_SCREEN_ON` según `FrameSchedule`. También lo hace en `onStart`. No depende de las fotos ni de una carga trabada, y sirve igual
para las 8 con la pantalla ya encendida y para un cambio de hora. Se descartan el `Handler` de las fotos, por esa dependencia, y una
segunda alarma a las 23, que no corrige un cambio de hora.

La opción se cambia solo entre `onStart` y `onStop`. Ponerla con la pantalla apagada deja un pedido activo que otro componente podría
convertir en un encendido (`PowerManagerService.LockList.gatherState`).

**Desde cuándo cuentan los 5 minutos.** Al soltarla, `WindowManagerService.setHoldScreenLocked` llama antes a
`PhoneWindowManager.screenOnStoppedLw`, que cuenta como actividad del usuario y reinicia el plazo completo, si el bloqueo no está
a la vista. Por eso son 5 minutos desde las 23:00, con los últimos 7 segundos atenuados.

### Cuándo se programa la alarma

| Momento | Qué pasa |
|---|---|
| Se abre la app o vuelve a estar a la vista | `onStart` la programa. Repetirlo no suma alarmas: reemplaza la anterior |
| Suena | Programa la siguiente. Enciende y abre solo si es hora de fotos |
| Se reinicia la tablet | Android borra las alarmas. Con `RECEIVE_BOOT_COMPLETED`, lo mismo que cuando suena. Sin él, nada hasta abrir la app |
| Cambia la hora o la zona | Solo la programa otra vez: no abre nada. Una alarma que quedó en el pasado suena enseguida, y la regla de la hora evita encender de noche |
| Se actualiza la app | Android conserva la alarma (`AlarmManagerService.UninstallReceiver`, `EXTRA_REPLACING`) |
| "Forzar detención" | Android borra la alarma y marca la app como detenida: no recibe avisos, tampoco el del reinicio, hasta que alguien la abra (`ActivityManagerService.forceStopPackage`, `FLAG_EXCLUDE_STOPPED_PACKAGES`) |
| Se cierra desde las recientes | Cierra la tarea y el proceso, pero no toca la alarma (`ActivityManagerService.removeTask`). Suena y abre la app |

`StartReceiver` lleva `exported="false"`: el sistema le llega igual, y otras aplicaciones no.

### La barra que queda encendida

**Causa, según el código:** al bloquear, el foco pasa a la pantalla de bloqueo, que pide otra cosa para la barra. Al desbloquear
vuelve a la app, y `onWindowFocusChanged` pide atenuarla enseguida. Pero el aviso de que la barra cambió por el bloqueo llega después,
por otro camino: `TabletStatusBar.setSystemUiVisibility` avisa a `WindowManagerService.updateStatusBarVisibilityLocked`, que borra el pedido
de todas las ventanas, también el nuevo. La app ya tiene el foco y no lo repite. Coincide con lo visto: la ventana queda en 0, y al
salir y volver sin bloqueo funciona.

**Arreglo:** pedirla 2 segundos después de recuperar el foco, cuando ese aviso ya pasó, en lugar de enseguida. Se descarta volver a
pedirla cada vez que se enciende: desharía el toque de quien quiere usar los botones de la barra.

### Horas de prueba

`app/build.gradle` pone las horas en `BuildConfig`, en minutos del día: 480 y 1380. Se cambian solo al compilar:

`./gradlew assembleDebug -Pxoom.start=640 -Pxoom.end=648`

La app no tiene ninguna opción para cambiarlas. `FrameScheduleTest` falla si una compilación con `check` no lleva 8 y 23. Se descartan
cambiar la hora de la tablet, que es un ajuste del usuario, y un aviso oculto que cambie las horas, que quedaría en la app.

### Prueba en la tablet

Antes de empezar se mira, sin cambiarlo, que `dumpsys power` diga `mStayOnConditions=0` y cuál es `mScreenOffTimeoutSetting`. Después
de cada instalación se abre la app, para que programe la alarma con sus horas.

1. **App adelante.** Versión con inicio a unos 18 minutos y fin 8 después. Se abre fuera de horario, se apaga sola a los 5 minutos,
   se la enciende con el botón y se vuelve a apagar (escenarios de noche). El usuario desenchufa el USB antes del inicio, mira cómo se enciende, y lo enchufa. El fin llega con una
   foto a la vista, y se apaga sola a los 5 minutos.
2. **Se salió de la app.** Versión con inicio a unos 4 minutos: se abre, se sale con el botón de inicio y se apaga la pantalla.
3. **App ya a la vista.** Versión con inicio a unos 3 minutos: se abre y se mira el inicio con la pantalla todavía encendida.
4. **Versión normal.** Se instala, se abre, y `dumpsys alarm` muestra el próximo encendido a las 8:00. Queda la noche real.

El reinicio se prueba solo con permiso aparte del usuario, con la versión normal y de día.

## Risks / Trade-offs

- [Al encenderla de noche, si el bloqueo se está yendo en ese momento, Android podría apagarla enseguida
  (`KeyguardViewMediator.handleKeyguardDone`)] → Lo muestra el escenario de noche en la tablet. Si pasa, se corrige antes del merge.
- [El bloqueo puede hacer su sonido al irse, a las 23:05 o a las 8] → Depende del volumen y de los ajustes de la tablet. El usuario lo
  nota en la noche real.
- [Si la app no logra abrirse en 10 segundos, la pantalla se apaga con el plazo de siempre] → No queda encendida sin límite.
- [Instalar una versión de prueba y olvidarla] → El último paso es la versión normal, y se comprueba con `dumpsys alarm`.
