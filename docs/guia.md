# Guía de armado y medición

## Cableado

![Cableado](cableado.png)

Los bornes salen de la etiqueta del módulo. De izquierda a derecha, con la etiqueta de frente:

| Borne | Qué va |
|---|---|
| L-out | Fase hacia la toma hembra |
| L-in | Fase que viene del enchufe, después del fusible |
| N-out | Neutro hacia la toma hembra |
| N-in | Neutro que viene del enchufe |
| N-in (el segundo) | Vacío: la etiqueta lo muestra unido al anterior |
| S | Vacío: es para una tecla de pared |

Datos de la etiqueta: 90 a 250 V, hasta 10 A (2200 W), WiFi de 2,4 GHz.

### Materiales

- Ficha y toma hembra de 10 A con tierra, norma IRAM
- Cable de 3 x 1 mm²
- Portafusible con fusible de 1 A lento
- Caja aislante cerrada donde entre el módulo (40 x 40 x 20 mm)
- 2 prensacables, borneras o punteras

### Armado

Trabajar siempre desenchufado de la pared. Conviene que lo haga o lo revise un electricista.

1. Identificar cada cable con el tester y marcarlo, sobre todo si son todos del mismo color.
2. Fase (marrón): del enchufe al fusible, y del fusible a `L-in`.
3. Neutro (celeste): del enchufe al primer `N-in`.
4. `L-out` y `N-out`: a la toma hembra.
5. Tierra (verde y amarillo): directo del enchufe a la toma, sin pasar por el módulo.
6. El segundo `N-in` y `S` quedan sin conectar.
7. Ajustar los prensacables y cerrar la caja.
8. Con el tester y todo desenchufado: continuidad de tierra a tierra, y ningún contacto entre fase, neutro y tierra. La fase puede no dar continuidad hasta la toma, porque el módulo está apagado.
9. Primera hora de uso con alguien presente. Si algo se calienta o huele, desenchufar.

El módulo es IP20: solo interior, lejos de humedad, cortinas y papel.

## Un día típico

![Día típico](dia-tipico.png)

Cargas iniciales en Smart Life: 10:00-10:45, 13:45-14:30, 17:30-18:15 y 21:15-22:00. Son estimaciones.

Después de abrirla una vez, la app sigue el horario sola, con la hora de la tablet. Si nadie eligió otras horas, empieza a las 8:00 y
termina a las 23:00:

- **A la hora de inicio** enciende la pantalla y muestra las fotos, aunque alguien haya salido de la app.
- **A la hora de fin** deja de mantener la pantalla encendida, y la tablet la apaga a los 5 minutos, su tiempo de apagado automático.
- **Fuera de ese horario**, si alguien la enciende, se ven las fotos y se vuelve a apagar sola.
- **Si la tablet se reinicia**, sigue el horario sin que nadie abra la app.

El bloqueo de la tablet tiene que ser el de deslizar. Con PIN o patrón, a la hora de inicio aparece el bloqueo en lugar de las fotos.

## Configuración

**Para abrirla:** tocar la pantalla y después el engranaje que aparece arriba a la derecha. El engranaje se va solo a los 5 segundos del
último toque, y las fotos siguen pasando mientras se ve. No hay clave.

**Para volver a las fotos:** tocar el botón de volver, en la barra de abajo. También se cierra sola después de un minuto sin uso.
Mientras está abierta, las fotos esperan.

Cada cambio vale enseguida, sin guardar ni reiniciar, y se conserva al cerrar la app, reiniciar la tablet o actualizar la app. Al
desinstalarla se pierde, y vuelven los valores iniciales: activado, de 8:00 a 23:00 y `DCIM/MarcoFotos`.

### Horas de inicio y de fin

Se eligen con minutos, entre las 0:00 y las 23:59, y valen para todos los días. El fin tiene que ser posterior al inicio, así que el
horario no puede cruzar la medianoche. Si no lo es, la app lo avisa debajo de las horas y sigue con el último horario válido.

### Carpeta de fotos

La lista muestra las carpetas del almacenamiento de la tablet que tienen fotos, con la cantidad de cada una. Para cambiarla, tocar otra.

- Busca hasta tres niveles, como `Pictures/Viajes/2026`. No muestra las carpetas ocultas ni `Android`, que es de las aplicaciones.
- La elegida aparece siempre, aunque tenga 0 fotos o ya no exista.
- Cuenta las fotos sueltas de cada carpeta, no las de sus subcarpetas: archivos `jpg`, `jpeg`, `png`, `gif`, `bmp` y `webp`. No los
  abre, así que una foto dañada se cuenta aunque después no se vea.

Si en la carpeta elegida no hay fotos para mostrar, la app lo avisa y vuelve a buscar cada 30 segundos. No cambia sola a otra carpeta.
La app solo lee las fotos: no las mueve, no las cambia ni las borra.

### Desactivar el portarretratos

**Para frenar la app:** apagar el interruptor "Portarretratos activado". Deja de mostrar fotos y de mantener la pantalla encendida, y no
la enciende a la hora de inicio, tampoco después de reiniciar la tablet. La configuración queda abierta, y la tablet apaga la pantalla
a los 5 minutos sin uso.

**Para que vuelva a funcionar:** abrir la app, que entra directo a la configuración, y encender el interruptor. Las horas y la carpeta
siguen como estaban.

Cerrarla desde las aplicaciones recientes no la frena: si está activada, a la hora de inicio se vuelve a abrir.

## Mediciones

Se hacen con el cargador directo a la pared, sin el módulo.

**Antes de empezar:** si la tablet está hinchada, tiene la pantalla levantada o se calienta mucho, no seguir. Hay que retirar la batería.

### Descarga, con el brillo definitivo

| Hora | Batería % |
|---|---|
| | 80 |
| +1 h | |
| +2 h | |
| +3 h | |
| +4 h | |

### Carga, con la pantalla encendida

| Dato | Valor |
|---|---|
| Hora al 45 % | |
| Hora al 78 % | |
| Minutos en total | |

### Control de 3 días, ya con el módulo

Debe quedar entre 40 y 85 %, sin bajar de un día al otro.

| Día | 8 h | 10 h | 14 h | 18 h | 23 h |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |
| 3 | | | | | |

### Fotos

- Carpeta donde están: `DCIM/MarcoFotos`, en el almacenamiento de la tablet, salvo que se elija otra en la configuración. Las
  subcarpetas no se leen.
- Cantidad aproximada: 10, vistas el 31/12/2026. Se pueden sumar o sacar sin reiniciar la app.
