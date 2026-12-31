# Design

## Context

El motivo está en `proposal.md`. Lo que condiciona el diseño:

- La computadora usa JDK 25 por defecto y también tiene JDK 17. No tiene Gradle como comando ni el SDK de Android.
- Los controles del flujo corren `./gradlew check --console=plain` tal cual, así que conviene que lo necesario esté en el
  repositorio.
- `xoom-dev` escribe código y configuración, y `xoom-tester` escribe los tests después, en el mismo commit.

## Goals / Non-Goals

**Goals:**
- Versiones fijas y una compilación que no descargue partes del SDK por su cuenta.
- Controles que se prueben también con ejemplos que incumplen, para saber que detectan algo.

**Non-Goals:**
- Clases de ejemplo en `core`, clase de arranque o carpetas vacías. Aparecen cuando una función las necesite.
- Tests que corran dentro de la tablet.

## Decisions

### Versiones

| Qué | Versión | Por qué |
|---|---|---|
| AGP | 8.13.0 | Funciona con JDK 17. AGP 9.x se descarta por ser un salto mayor que esta app no necesita |
| Gradle | 8.13 | El mínimo de AGP 8.13. El wrapper lleva también la suma SHA-256 publicada por Gradle |
| `compileSdk` y build-tools | 35 y 35.0.0 | AGP 8.13 admite hasta API 36, y 35.0.0 son sus build-tools |
| `minSdk` y `targetSdk` | 15 y 15 | La única tablet es API 15. No se publica en tiendas, que piden un `targetSdk` nuevo |
| Lenguaje | Java 8 | JDK 17 todavía lo compila y AGP lo traduce para Android viejo |
| Tests | JUnit 4.13.2 | AGP lo corre sin otro plugin. JUnit 5 necesitaría uno más |

Que 35.0.0 sean las build-tools de AGP 8.13 no se volvió a consultar en su documentación: lo comprueba la tarea 1.1.

Los archivos de Gradle van en Groovy (`*.gradle`), porque son los que el flujo mira para saber si la evidencia quedó vieja.

**Si AGP 8.13 no compila con `minSdk 15`:** la tarea 1.1 se detiene con el error exacto. No se sube `minSdk` ni se prueba otra
versión sin permiso. La alternativa a evaluar es AGP 7.4.2, que también habría que confirmar, y cambia Gradle y los paquetes del
SDK. Por eso el usuario decide y la propuesta se corrige.

### JDK 17 sin depender de la computadora

`gradle/gradle-daemon-jvm.properties` pide JDK 17 para compilar, sin rutas. Se descarta `org.gradle.java.home` porque guardaría
una ruta de la computadora en git. No se configura ningún servicio que descargue un JDK.

Falta confirmar que Gradle 8.13 arranque desde JDK 25 y encuentre el 17. Si no, `JAVA_HOME` apunta al JDK 17 al correr los
comandos, también los del flujo, y eso se documenta en `AGENTS.md`.

### SDK sin descargas automáticas

`gradle.properties` lleva `android.builder.sdkDownload=false`: si falta un paquete, la compilación falla y no lo descarga. La
ubicación del SDK sale de `ANDROID_HOME` o de `local.properties`, que git ya ignora.

### Módulos y paquetes

- `core`: paquete `xoom.frame.core`, módulo Java sin plugin de Android. Al principio no tiene código propio.
- `app`: paquete e identificador `xoom.frame`. Depende solo de `core`. La pantalla va en `ui`.

### Una sola variante, con firma v1

Se deja solo la variante `debug`, que es la que se instala; `release` se desactiva. La firma v1 se activa de forma explícita, sin
confiar en el valor por defecto. La clave es la de desarrollo, que las herramientas de Android crean fuera del repositorio.

`check` depende de armar la APK. El test busca los archivos de la firma v1 en `META-INF`. No valida la firma con Java, porque
las versiones nuevas de Java pueden rechazar SHA-1, que usan las firmas para Android tan viejos. Que la firma sirve lo confirma
la instalación.

`check` incluye lint, el control de AGP. Se apaga solo su aviso por `targetSdk` viejo (`ExpiredTargetSdkVersion`), que es una
regla de la tienda. Si aparece otro error, se corrige o se consulta.

### Pantalla de inicio

Una `Activity` con fondo negro y el texto "Portarretratos" centrado, con un tema de Android sin título y a pantalla completa. Al
recuperar el foco vuelve a pedir que se oculte o atenúe la barra de abajo. Las dos formas de pedirlo existen desde API 14.

### Los controles son tests de JUnit

Se descarta sumar una herramienta como ArchUnit, porque sería una dependencia más.

- **`ArchitectureTest`**, en `core`, lee los `.java` de los dos módulos. Las reglas van en una clase auxiliar de tests que recibe
  una carpeta. Así se aplican al proyecto y a ejemplos temporales que las incumplen. Todo esto lo escribe `xoom-tester`: esta
  propuesta autoriza a crear estas reglas. `xoom-dev` deja la configuración que le pasa las carpetas y las declara como entradas,
  porque sin eso Gradle no repetiría el test al cambiar `app`.
- **`LimitsTest`**, en `app`, compara lo aceptado, escrito en el test, con lo real. La compilación le da el manifiesto final de la
  APK y la lista de dependencias resueltas de `core` y `app`: para compilar, para ejecutar, de los tests y de procesadores de
  anotaciones, incluidos los `.jar` sueltos. Aceptar algo nuevo es cambiar esa lista, y eso lo decide el usuario.
- **`ApkTest`**, en `app`, recibe de la compilación la APK y su manifiesto final.

Detalles de las reglas de arquitectura:

- Las de imports se aplican a `src/main`; la de 300 líneas, también a los tests.
- Cuentan los imports, los `static`, los `*` y los nombres completos. No cuentan los comentarios ni los textos entre comillas.
- `core` puede usar `java.*`, `javax.*` y su propio paquete. `app` suma `android.*`, `org.json.*` (viene con Android), `core` y
  sus propios paquetes.
- `xoom.frame.R`, que generan las herramientas de Android, se puede importar desde cualquier carpeta de `app`.

## Risks / Trade-offs

- [Lo que falta confirmar puede fallar] → La tabla "Sin confirmar" de `proposal.md` dice cómo se comprueba cada punto y qué se hace.
- [El control de Java solo ve `java.time` y `java.util.stream`, no todo lo que falta en API 15] → Lint suele avisar en `app`, pero
  no está confirmado que cubra API 15 ni `core`. La prueba en la tablet es la comprobación final.
- [Dos clases del mismo paquete pueden depender una de otra sin imports, y el control no lo ve] → Es una regla sobre
  importaciones. Eso queda para `architecture-reviewer`.
- [El control de dependencias no mira los plugins de Gradle] → El único es AGP, con versión fija y a la vista en el commit.
- [Si se pierde la clave de desarrollo, no se puede actualizar la app sin desinstalarla] → Por ahora no guarda datos.
