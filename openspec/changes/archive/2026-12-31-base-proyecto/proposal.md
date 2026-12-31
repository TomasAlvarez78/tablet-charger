# Proposal

## Why

Todavía no hay código. Antes de sumar funciones hace falta una app mínima que se instale en la Xoom y un control automático
que sostenga las reglas de `AGENTS.md` desde el principio.

## What Changes

- Un proyecto Gradle con dos módulos: `core` (Java puro) y `app` (Android).
- Una app mínima, "Portarretratos", que se instala y abre en la Xoom con una pantalla de inicio simple. Sin funciones.
- `./gradlew check` compila todo, arma la APK y corre los tests en la computadora, sin la tablet.
- Un test de arquitectura: qué puede importar cada módulo y carpeta, sin importaciones circulares, máximo 300 líneas por
  archivo.
- Un control que falla si aparece una dependencia o un permiso de Android que el usuario no aceptó.

**Queda afuera:** carrusel, horarios, registro de batería, control del DOMO, ícono propio y publicación en tiendas.

**"Lo que nunca debe hacer":** no toca nada. La app no pide permisos, tampoco el de internet, y no tiene dependencias. JUnit se
usa solo en los tests.

## Capabilities

### New Capabilities

- `app-instalable`: la app se instala en la Xoom y abre en su pantalla de inicio.
- `controles-proyecto`: un comando comprueba en la computadora que el proyecto compila y respeta sus límites.

### Modified Capabilities

Ninguna.

## Impact

Archivos nuevos en `core/`, `app/`, `gradle/` y la raíz. En `AGENTS.md` cambian el estado y lo necesario para compilar.

### Qué hay que instalar, con permiso del usuario

Nada de esto se instaló ni se descargó. La tarea 1.1 no puede empezar sin este permiso.

| Qué | Versión | Para qué |
|---|---|---|
| Android SDK Command-line Tools | la actual | Trae `sdkmanager`, que instala el resto. No participa en la compilación |
| `platforms;android-35` | API 35 | Compilar. No limita dónde se instala la app: eso lo define `minSdk 15` |
| `build-tools;35.0.0` | 35.0.0 | Armar y firmar la APK. Es la versión que espera AGP 8.13 |
| `platform-tools` | la actual | Trae `adb`, para instalar en la tablet |

Hay que aceptar las licencias del SDK, y eso lo hace el usuario. La primera compilación descarga además, en la computadora,
Gradle 8.13, Android Gradle Plugin (AGP) 8.13.0 y JUnit 4.13.2, con lo que cada uno necesita. JDK 17 ya está instalado.

### Sin confirmar

| Qué no se sabe | Cómo se comprueba | Si falla |
|---|---|---|
| Si AGP 8.13 compila con `minSdk 15` | Tarea 1.1, con `./gradlew check` | Se para y decide el usuario. Alternativa a evaluar: AGP 7.4.2, con su Gradle y su SDK |
| Si `./gradlew` arranca desde JDK 25, el actual de la computadora, y usa solo el JDK 17 para compilar | Tarea 1.1, sin cambiar el JDK actual | Se corre con `JAVA_HOME` apuntando al JDK 17, sin guardar esa ruta en git |
| Si la firma v1 de la APK sirve en Android 4.0.4 | Un test ve que la APK la lleva; la instalación en la tablet confirma que sirve | Se para y se corrige la firma antes de seguir |
| Si el `adb` actual funciona con Android 4.0.4 | Prueba en la tablet | Se para y decide el usuario: un `platform-tools` anterior o copiar la APK a mano |
| Si la barra de abajo de la Xoom se puede ocultar | Prueba en la tablet | Queda atenuada: es posible que Android 4.0 no permita ocultarla en tablets |

### Qué acepta el usuario al aprobar

- Instalar y descargar lo de arriba.
- Que "pantalla completa" sea sin título ni barra propia de la app, y con la barra de abajo oculta o, si no se puede, atenuada.
- El nombre "Portarretratos" y el identificador `xoom.frame`. Cambiar el identificador más adelante obliga a reinstalar.
- Una sola versión de la app, con la firma de desarrollo de esta computadora. Para actualizarla desde otra hay que copiar esa
  clave o desinstalar antes.
