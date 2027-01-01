# Proposal

## Why

Hoy la pantalla queda encendida mientras la app está a la vista, también de noche, y a la mañana hay que prenderla con el botón.
El portarretratos tiene que funcionar solo: fotos de 8 a 23 h y pantalla apagada de noche.

## What Changes

- **A las 8:** la pantalla se enciende y se ven las fotos, aunque alguien haya salido de la app.
- **A las 23:** la app deja de mantener la pantalla encendida, y la tablet la apaga sola a los 5 minutos.
- **De noche:** si alguien la enciende, se ven las fotos y se vuelve a apagar sola a los 5 minutos.
- **Después de reiniciar la tablet** el horario sigue funcionando sin abrir la app.
- **Bloqueo:** con la app adelante, el bloqueo deslizante no tapa las fotos.
- **Barra de abajo:** se vuelve a atenuar después de bloquear y desbloquear.

**Queda afuera:** la configuración (elegir la carpeta, activar o desactivar el portarretratos), que es el próximo cambio,
`configuracion`; cambiar las horas; registrar la batería; controlar la carga.

**"Lo que nunca debe hacer":** no toca nada. No usa internet ni suma dependencias. Sí suma permisos, que decide el usuario.

## Capabilities

### New Capabilities

- `horario-pantalla`: cuándo se enciende la pantalla, cuándo se deja apagar y qué pasa de noche y tras un reinicio.

### Modified Capabilities

- `carrusel-fotos`: la pantalla se mantiene encendida solo de 8 a 23 h; y cambia el nombre de un test en "Solo lectura".
- `app-instalable`: la barra de abajo también queda atenuada después de desbloquear.
- `controles-proyecto`: los permisos aceptados pasan de ninguno a dos.

## Impact

Código nuevo en `core`, en `power` y en la raíz de `app`; cambian `MainActivity`, el manifiesto, `app/build.gradle` y `LimitsTest`.
En la documentación, `AGENTS.md` y `docs/guia.md`.

### Decisión del usuario: permisos

Android los concede al instalar y no pregunta nada en la tablet.

| Permiso | Para qué | Sin él |
|---|---|---|
| `WAKE_LOCK` | Encender la pantalla a las 8 | El encendido a las 8 no es confiable: con la app adelante, que es lo normal, la pantalla no se enciende. El motivo está en `design.md` |
| `RECEIVE_BOOT_COMPLETED` | Enterarse de que la tablet se reinició | Android borra las alarmas al reiniciar. Si la tablet se reinicia o se queda sin batería, no se enciende a las 8 hasta que alguien abra la app |

Recomendación: aceptar los dos. El primero es imprescindible. El segundo es la tarea 2.3: si se rechaza, se quita esa tarea, su
requisito y su permiso, y el resto no cambia.

No hacen falta permisos para apagar la pantalla, pasar el bloqueo, programar la alarma ni enterarse de un cambio de hora.

### Qué acepta el usuario al aprobar

- **Los 5 minutos se cuentan desde las 23:00**, aunque nadie toque la tablet desde antes. Si alguien la toca después, desde ese
  último toque. El tiempo es el configurado en la tablet: la app no lo lee ni lo cambia. Puede sumarse hasta un minuto.
- **De noche siguen pasando las fotos** hasta que la pantalla se apaga. Con la pantalla apagada, el carrusel se detiene.
- **A las 8 la app se abre sobre lo que haya**, también si alguien está usando otra aplicación.
- **Si alguien apaga la pantalla de día con el botón**, sigue apagada hasta que la enciendan o hasta las 8 del día siguiente.
- **El bloqueo deslizante ya no aparece con la app adelante.** Si algún día se pone un PIN, sí aparece, también a las 8.
- **Después de reiniciar entre las 8 y las 23**, las fotos se abren solas. De noche, solo queda programado el próximo encendido.
- **La hora es la de la tablet.** Si está mal, el horario también. Al corregirla, la app vuelve a calcular el próximo encendido.
- **Enchufar el cargador enciende la pantalla**, también de noche. Lo hace Android, no la app, y se apaga sola como siempre.
- **Cómo frenar la app hasta que exista `configuracion`:** en los ajustes de Android, Aplicaciones, Portarretratos, "Forzar
  detención". Borra la alarma, y la app no vuelve sola, ni al reiniciar, hasta que alguien la abra.
- **Cerrarla desde las aplicaciones recientes no alcanza:** la alarma queda y la app vuelve a abrirse a las 8.

### Decisión del usuario: prueba en la tablet

No se cambia la hora ni ningún ajuste de la tablet.

| Qué | Lo autoriza |
|---|---|
| Instalar sobre la app, tres veces, una versión de prueba que solo cambia las horas. En total, cerca de una hora. Al final se instala la normal | Aprobar esta propuesta |
| Pedirle al usuario que desenchufe el cable USB unos minutos y mire si se enciende. Con el cable puesto, la tablet puede no dormirse del todo y la prueba no valdría | Aprobar esta propuesta |
| Dejar la app una noche real. El usuario mira a las 23:10 y a las 8:00 | Aprobar esta propuesta |
| Reiniciar la tablet una vez | **Un permiso aparte.** Sin él, el reinicio queda sin probar y el informe lo dice |

### Verificado y sin confirmar

Verificado en el código público de Android 4.0.4 (`android-4.0.4_r1.1`); los detalles están en `design.md`. Motorola pudo haber
cambiado algo en la Xoom, así que lo que se ve lo confirma la tablet.

| Qué no se sabe | Cómo se comprueba | Si falla |
|---|---|---|
| Que la causa de la barra encendida sea la que muestra el código de Android | En la tablet: bloquear, desbloquear y mirar a los 5 segundos | Se corrige antes de aprobar el merge |
| Que al encenderla de noche dure los 5 minutos y no se apague enseguida, por cómo Android suelta el bloqueo | En la tablet, fuera de horario | Se corrige antes de aprobar el merge |
| Que se encienda estando dormida del todo | Con el cable desenchufado, y en la noche real | Se corrige antes de aprobar el merge |
