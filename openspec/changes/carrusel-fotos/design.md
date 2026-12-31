# Design

## Context

El motivo está en `proposal.md`. Lo que condiciona el diseño:

- `MainActivity` está en `ui` y es la entrada del manifiesto. `photos` y `ui` no se pueden importar entre sí, y `ui` no puede
  importar a la raíz si la raíz la importa a ella, porque sería un ciclo.
- Los tests corren en la computadora, donde no se pueden abrir imágenes de Android. Lo que se decide va en `core`.
- La pantalla es de 1280 x 800, con 1280 x 752 para la app.

## Goals / Non-Goals

**Goals:**
- Que orden, salteo, giro y tamaño se prueben sin la tablet.
- Una sola foto cargándose por vez.

**Non-Goals:**
- Cargar fotos por adelantado o guardarlas en una memoria intermedia. Con 30 segundos por foto no hace falta.
- Recordar la ronda cuando Android cierra la app.
- Fotos espejadas por EXIF: las cámaras anotan giros, y las otras se muestran sin girar.

## Decisions

### Qué va en cada lugar

| Clase | Lugar | Qué hace |
|---|---|---|
| `PhotoOrder` | `core` | Elige el próximo nombre de la lista que recibe, con el `Random` que le pasan, y anota el que se vio |
| `PhotoFit` | `core` | Con el tamaño de la foto, su valor EXIF y el de la pantalla, da la reducción al leer, el giro y la escala |
| `Carousel` | `core` | Pide nombres a `PhotoOrder` hasta que una foto se carga o no quedan |
| `PhotoFolder` | `photos` | Lista los archivos de la carpeta que recibe y carga uno como imagen |
| `PhotoScreen` | `ui` | Vista negra que muestra un texto o una foto |
| `MainActivity` | raíz | Une lo anterior: tiempo, carga fuera del hilo de la pantalla y ventana |

`MainActivity` pasa de `ui` a la raíz: es la clase de arranque que prevé `AGENTS.md`. Se descarta dejarla en `ui` y sumar otra
clase que la conecte desde afuera, porque es más código para lo mismo. Cambia su nombre en el manifiesto, no el de la app.

`Carousel` recibe quien carga las fotos por una interfaz mínima, anidada en ella. La necesita el test, que usa fotos simuladas.

### Orden

`PhotoOrder` guarda los nombres vistos en la ronda y el último. En cada cambio recibe la lista actual y elige al azar entre los que
no se vieron. Si no queda ninguno, empieza otra ronda sin el último, salvo que sea el único. Se descarta mezclar la lista al
empezar la ronda: habría que corregirla con cada foto que se suma o se saca.

Una foto se anota como vista recién cuando aparece en la pantalla, no al elegirla.

### Qué se saltea

`Carousel` trabaja sobre una copia de la lista. Si un archivo no carga, lo saca de la copia y pide otro, así que cada uno se prueba
como mucho una vez por cambio. No se anota como visto ni como malo: una foto que todavía se está copiando entra cuando está
completa.

No se filtra por extensión. Es foto lo que Android puede abrir. Un archivo ajeno cuesta un intento fallido por cambio.

### Carpeta

`MainActivity` arma la ruta con `Environment.getExternalStoragePublicDirectory(DIRECTORY_DCIM)` y `MarcoFotos`, que en la Xoom es
`/mnt/sdcard/DCIM/MarcoFotos`. Escribirla fija da un aviso de lint. `PhotoFolder` la recibe, y el test usa una temporal.

Se lee antes de cada foto; son pocos archivos. Si falta o el almacenamiento no está disponible, `listFiles()` da `null`, que se
trata como vacía. No se pregunta por el estado del almacenamiento, porque el mensaje es el mismo.

### Cargar una foto

1. Leer solo el tamaño y el tipo. Si no es una imagen, no carga.
2. Si es JPEG, leer el giro con el `ExifInterface` de Android, que existe desde API 5. En otros tipos no hay giro.
3. Leerla con `inSampleSize`: la mayor potencia de 2 que no la deja más chica que el tamaño en que se va a ver. Android redondea a
   potencias de 2, y así el cálculo dice lo que de verdad pasa.
4. Girarla y reducirla en un solo paso a ese tamaño, y liberar la leída si es otra imagen. Si es más chica que la pantalla, no se
   agranda en memoria: lo hace la vista al dibujarla (`FIT_CENTER`).

Una foto lista ocupa como mucho 1280 x 752 x 4 bytes, unos 3,9 MB, y la leída en el paso 3 menos de cuatro veces eso. Con la
que está en pantalla, el pico calculado es de menos de 24 MB. Si no alcanza la memoria (`OutOfMemoryError`), cuenta como que no
carga. Se descartan `largeHeap` y los colores de 16 bits, que se ven peor.

La pantalla disponible sale de `getResources().getDisplayMetrics()`, que ya descuenta la barra de abajo.

### Tiempo y vida de la pantalla

- `onStart` pide una foto. Al mostrarla, o al mostrar el mensaje, programa el pedido siguiente a 30 segundos con un `Handler`. Así
  no se juntan dos pedidos aunque una carga tarde.
- La lista, la elección y la carga corren en un `AsyncTask`, que ya corre de a uno y avisa en el hilo de la pantalla.
- `onStop` cancela el pedido programado y la carga en curso. Lo que llegue tarde se libera sin mostrarse.
- Al poner una foto nueva se libera la anterior, después de sacarla de la vista. Al mostrar el mensaje, también.
- El manifiesto declara que la app atiende sola los cambios de orientación, tamaño, teclado y base (`configChanges`). Si no, Android
  la crearía de nuevo y se perdería la ronda. La vista reacomoda la foto; la siguiente ya se carga con el tamaño nuevo.
- La ventana lleva `FLAG_KEEP_SCREEN_ON`. Se descarta `WakeLock`, que necesita un permiso.
- Se conserva el pedido de ocultar o atenuar la barra al recuperar el foco.

### Nada de las fotos en los logs

La app no escribe nombres, rutas ni errores de carga en el log.

### Prueba en la tablet

- Los tres archivos de prueba se crean en la computadora, sin usar fotos del usuario: un `.jpg` más chico que la pantalla, con giro
  de 90 grados anotado y una marca en su lado de arriba; un `.jpg` dañado, con bytes que no son una imagen; y un texto. Llevan un
  nombre propio, como `xoom-test-…`, y antes de copiarlos se comprueba que no exista otro igual. Se borran por su nombre completo.
- Las fotos se distinguen por capturas de pantalla tomadas entre cambios, que quedan solo en la carpeta de evidencia. El informe no
  lleva nombres ni describe las fotos. La comparación de la carpeta tampoco los lleva: solo dice si es igual.
- Con el USB conectado, la tablet puede tener activa la opción de no apagar la pantalla. Por eso se mira también quién la mantiene.

## Risks / Trade-offs

- [La pantalla encendida gasta batería, también de noche] → Se apaga con el botón hasta que exista `horario-pantalla`.
- [Una foto muy pesada o de un tipo de JPEG que Android 4.0.4 no abre se saltea sin aviso] → La prueba en la tablet cuenta las fotos
  de una ronda.
- [Una foto cortada puede verse incompleta, porque Android abre la parte que hay] → Se acepta: detectarlo pide revisar el archivo a
  mano.
