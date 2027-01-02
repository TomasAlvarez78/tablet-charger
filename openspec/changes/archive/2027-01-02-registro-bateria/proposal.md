# Proposal

## Why

Los horarios del cargador en Smart Life son estimaciones: nadie midió cuánto baja la batería mostrando fotos ni cuánto sube al cargar.
Con esos dos datos se ajustan los horarios, y después se decide si vale la pena que la app controle la carga.

## What Changes

- **Registro:** la app anota la batería cada cuarto de hora mientras está a la vista, al aparecer, al dejar de verse, y cuando se conecta o
  se corta el cargador. Cada anotación tiene fecha y hora, porcentaje, si está el cargador, temperatura y voltaje.
- **Sección "Batería" en la configuración:** cuánto cambia por hora en uso, al cargar y dormida, y las últimas anotaciones.
- **30 días:** lo más viejo se borra solo. Queda en el espacio privado de la app.

**Queda afuera:** encender o apagar el cargador, el mínimo y el máximo de carga (van en `control-carga`), gráficos, avisos, exportar o
borrar el registro a mano, y opciones para cambiar cada cuánto se anota.

**"Lo que nunca debe hacer":** no toca nada. Sin internet, sin dependencias y sin permisos nuevos. Solo se borran anotaciones de la app,
nunca fotos.

## Capabilities

### New Capabilities

- `registro-bateria`: cuándo se anota la batería, qué se guarda, cómo se calculan los promedios y qué se ve.

### Modified Capabilities

Ninguna. La pantalla, el horario y los permisos siguen como dicen `horario-pantalla`, `configuracion` y `controles-proyecto`.

## Impact

Código nuevo en `core`, `power`, `ui` y la raíz de `app`. Cambian `MainActivity`, `SettingsScreen` y `AndroidManifest.xml`, que suma quién
recibe los avisos del cargador. En la documentación, `AGENTS.md` y `docs/guia.md`.

### Decisiones del usuario

Nada de esta tabla está confirmado todavía. Aprobar la propuesta acepta las recomendaciones, salvo que el usuario diga otra cosa.

| # | Qué falta confirmar | Recomendación |
|---|---|---|
| 1 | Qué tiene cada anotación | Fecha y hora, porcentaje, si está el cargador, temperatura y voltaje |
| 2 | Cada cuánto se anota | En los minutos 0, 15, 30 y 45 con la app a la vista, también con la configuración abierta. Además, al aparecer, al dejar de verse y con cada cambio del cargador |
| 3 | Qué pasa de noche | La app no despierta la tablet para anotar. Compara la anotación de cuando se apagó la pantalla con la siguiente, y lo muestra como un tercer promedio, "Dormida o fuera de la app" |
| 4 | Qué pasa desactivado | No anota nada, tampoco el cargador, porque desactivado la app no hace nada. Lo ya anotado se conserva y se puede ver |
| 5 | Qué se ve | Tres promedios y las últimas 20 anotaciones, la más nueva arriba, debajo de las horas |
| 6 | De qué días son los promedios | De todo lo guardado, hasta 30 días |
| 7 | Cómo evitar que un corte corto ensucie los promedios | No cuentan los tramos de menos de 30 minutos. Un corte de 2 minutos separa la carga en dos tramos |
| 8 | Desde cuándo se muestra un promedio | Desde 2 horas sumadas de ese tipo. Antes dice "todavía no hay datos suficientes" |
| 9 | Cuánto se guarda | 30 días |

### Qué acepta el usuario al aprobar

- **Al conectar el cargador con la tablet dormida, la pantalla se prende.** Según su código, lo hace Android 4.0.4 sin que la app
  intervenga; en la Xoom se confirma en la prueba. La app no la mantiene, y se apaga sola con el tiempo de la tablet.
- **Un aviso del cargador puede anotarse tarde** si la tablet se vuelve a dormir antes de entregarlo. La app no la mantiene despierta.
- **"Carga" es el cargador de pared.** El cable USB a la computadora no cuenta como cargador.
- **"En uso" es la app a la vista**, con fotos o con la configuración. Al cargar, también se mide solo así.
- **El porcentaje es el que informa Android**, de a 1 %. Por eso los promedios necesitan varios tramos.
- **Si la fecha de la tablet se adelanta mucho por error**, lo que queda con más de 30 días se borra y no vuelve.
- **Desinstalar la app borra el registro.** Actualizarla no.

### Decisión del usuario: prueba en la tablet

Una sola sesión de unos 15 minutos, con una sola espera: llegar al próximo cuarto de hora.

| Qué | Lo autoriza |
|---|---|
| Instalar sobre la app, abrirla, cambiar sus horas y su interruptor, leer su registro, y dejar la configuración como estaba | Aprobar esta propuesta |
| Pedirle al usuario que enchufe y desenchufe el USB y el cargador de la tablet, y que mire la pantalla. El módulo y los 220 V no se tocan | Aprobar esta propuesta |

No se reinicia la tablet ni se cambian su fecha o sus ajustes. **Queda sin probar en la tablet:** una noche real, los promedios con datos
reales, el borrado a los 30 días, un cambio de hora, un reinicio, y si un aviso del cargador llega enseguida con la tablet en sueño
profundo. Los cálculos, el borrado y el cambio de hora se prueban en la computadora.
