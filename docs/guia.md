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

Después de abrirla una vez, la app sigue el horario sola, con la hora de la tablet:

- **A las 8 h** enciende la pantalla y muestra las fotos, aunque alguien haya salido de la app.
- **A las 23 h** deja de mantener la pantalla encendida, y la tablet la apaga a los 5 minutos, su tiempo de apagado automático.
- **De noche**, si alguien la enciende, se ven las fotos y se vuelve a apagar sola.
- **Si la tablet se reinicia**, sigue el horario sin que nadie abra la app.

El bloqueo de la tablet tiene que ser el de deslizar. Con PIN o patrón, a las 8 h aparece el bloqueo en lugar de las fotos.

**Para frenar la app, por ahora:** en los ajustes de Android, Aplicaciones, Portarretratos, tocar "Forzar detención". La app no vuelve
sola, ni siquiera después de reiniciar la tablet, hasta que alguien la abra. Cerrarla desde las aplicaciones recientes no alcanza: a
las 8 h se vuelve a abrir.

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

- Carpeta donde están: `DCIM/MarcoFotos`, en el almacenamiento de la tablet. Las subcarpetas no se leen.
- Cantidad aproximada: 10, vistas el 31/12/2026. Se pueden sumar o sacar sin reiniciar la app.
