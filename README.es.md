<div align="center">

<img src="docs/screenshots/icon.png" width="116" alt="Icono de Atril">

# Atril

**Tu biblioteca de RomM y tus partidas guardadas, en todas las pantallas donde juegas.**

Portátiles Android, Steam Deck y Linux de escritorio — una sola biblioteca, un solo juego de partidas, sin copiar nada a mano.

[![Última versión](https://img.shields.io/github/v/release/davidadrianrg/atril?style=flat-square&label=%C3%BAltima%20versi%C3%B3n)](https://github.com/davidadrianrg/atril/releases/latest)
![Plataformas](https://img.shields.io/badge/plataformas-Android%208%2B%20%7C%20Linux%20x86__64%20%2B%20aarch64-2ea44f?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin%20multiplataforma-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Licencia](https://img.shields.io/badge/licencia-MIT-blue?style=flat-square)

[English](README.md) · **Español**

</div>

---

**Atril** es un cliente gratuito y de código abierto para [RomM](https://github.com/rommapp/romm) que hace tres cosas como es debido:

- **Descarga tus ROMs** directamente a la estructura de carpetas que esperan tus emuladores y frontends — con cola, reanudación, comprobación de hashes y modo solo Wi‑Fi.
- **Mantiene tus partidas sincronizadas** (opcional, desactivado por defecto) entre el portátil, el PC y tu servidor RomM con el Device Sync Protocol de RomM — con resolución real de conflictos, copias de seguridad versionadas y restauración en un toque.
- **Ordena tu frontend** (opcional) exportando las `gamelist.xml` de ES-DE desde esa misma biblioteca.

Funciona de forma nativa en **Android** (móvil o portátil) y en **Linux** (AppImage para x86_64 y aarch64 con el runtime Java incluido). Las dos apps comparten el mismo núcleo en Kotlin, así que biblioteca, descargas y sincronización se comportan igual en todas partes.

<p align="center">
  <img src="docs/screenshots/desktop-platforms.png" alt="Atril para Linux — panel de plataformas" width="860">
</p>

<p align="center">
  <img src="docs/screenshots/android-library.png" alt="Biblioteca Android con carátulas" width="190">
  &nbsp;
  <img src="docs/screenshots/android-sync.png" alt="Pantalla de sincronización de saves en Android" width="190">
  &nbsp;
  <img src="docs/screenshots/android-qr-login.png" alt="Inicio de sesión con QR" width="190">
  &nbsp;
  <img src="docs/screenshots/android-settings.png" alt="Servidor configurado" width="190">
</p>

<p align="center"><sub>Panel de plataformas en Linux · Android: biblioteca, sincronización de saves, acceso con QR, servidor conectado</sub></p>

## Qué hace

### Biblioteca y descargas

- Explora todas las plataformas de tu servidor RomM con carátulas, detalles de IGDB y capturas. Busca en toda la plataforma y filtra **Todas / Faltantes / Descargadas**.
- **Cola de descargas** con 1–5 descargas en paralelo, cancelar/reintentar, reanudación automática si se corta la conexión, descompresión en streaming para ROMs `.zip`, verificación por hash y comprobación de espacio libre.
- **Solo Wi‑Fi** para descargas, sin gastar datos móviles.
- **Escanear biblioteca** detecta los juegos que ya tienes en disco (por ejemplo copiados desde el PC) y los marca como descargados.
- **Sube a RomM una ROM que tengas** en el dispositivo.
- Vista **Estantería** con tus juegos descargados, agrupando los títulos multidisco en una sola entrada. Cada carátula conserva su proporción real (cuadrada, 4:3, retrato…) y la balda sigue el tema Material 3 claro/oscuro de la app; el comportamiento está inspirado en la estantería de Jump, sin reutilizar código ni assets.

### Sincronización de saves sin perder partidas

- Basada en el [Device Sync Protocol](https://docs.romm.app/latest/developers/device-sync-protocol/) de RomM: el servidor decide qué debe subir o bajar cada dispositivo en vez de copiar ficheros a ciegas.
- Compatible con los emuladores que la gente usa de verdad — RetroArch, melonDS, PPSSPP, AetherSX2/NetherSX2, ARMSX2, ARMSX3, Dolphin, Azahar, Cemu, Eden, hakuX y juegos nativos de Android — con emulador configurable por plataforma.
- **Políticas de conflicto**: preguntar siempre, conservar siempre el local, conservar siempre el del servidor o **gana el más reciente** (compara la fecha de modificación local con la del servidor; si la fecha del servidor no se conoce, pregunta).
- **Copias de seguridad antes de sobrescribir**: cuando se reemplaza un save se guarda la copia anterior y la app recuerda si venía de este dispositivo o del servidor. Por defecto se conservan las últimas 10 copias por fichero (configurable: 3 / 5 / 10 / 20) y se pueden restaurar desde el detalle del juego — al restaurar, la copia también se sube a RomM para que llegue al resto de dispositivos.
- **Sincronización automática**: periódica en segundo plano (con restricciones de Wi‑Fi y carga) y subida inmediata opcional cuando cambia un save, mediante un servicio vigilante en primer plano.
- `content_hash` correcto (MD5 del blob subido) en cada subida, para que RomM y la app siempre coincidan en qué cambió.

| Política de conflicto | Qué ocurre |
|---|---|
| **Preguntar** (por defecto) | Muestra el conflicto con ambas fechas; eliges local o servidor |
| **Siempre local** | Sube el save de este dispositivo; antes respalda la copia del servidor |
| **Siempre servidor** | Baja el save del servidor; antes respalda la copia local |
| **Gana el más reciente** | Conserva la copia modificada más recientemente; pregunta si la fecha del servidor no se conoce |

### Frontends y metadatos

- **ES-DE** (opcional, desactivado por defecto): genera los `gamelist.xml` con merge no destructivo, así tus ediciones manuales sobreviven. Activa **Usar ES-DE** en Ajustes para mostrar su carpeta de datos y habilitar la exportación de gamelists y media descargada.
- Los nombres de plataforma, las carpetas y las extensiones siguen las convenciones de ES-DE y de los emuladores, para que las descargas caigan donde tu frontend ya mira.

### App de escritorio

- Panel de plataformas con número de ROMs, visibilidad por plataforma y ajustes por plataforma.
- Biblioteca, Estantería, Descargas, Saves y Ajustes — mismo motor que Android, incluidos conflictos, copias de seguridad y exportación a ES-DE.
- Comprobación de actualizaciones contra GitHub Releases.

### Mando y teclado

En Android puedes manejar toda la app con mando o teclado (sin librerías nuevas: eventos nativos `KeyEvent`) y siempre ves dónde está el foco: el elemento enfocado muestra un **borde de 2,5 dp con `colorScheme.primary`, un tinte y un ligero aumento de escala**, tanto en tema claro como oscuro. Solo hay un foco a la vez, cada pantalla y hoja inferior recibe foco inicial, al cerrar una hoja el foco vuelve a la tarjeta que la abrió, las listas hacen scroll para mantener visible el elemento enfocado y el toque con dedo sincroniza el foco con lo pulsado.

| Mando / teclado | Acción |
|---|---|
| D-pad / stick / flechas (`KEYCODE_DPAD_*`) | Mueve el foco arriba / abajo / izquierda / derecha |
| A, Enter, centro del D-pad | Activa el elemento enfocado |
| B, Esc, Atrás | Vuelve atrás / cierra la hoja o el diálogo |
| LB / RB (L1 / R1) | Pestaña anterior / siguiente |
| Start | Abre Ajustes (o vuelve a Estantería si ya estás en Ajustes) |

Funciona en Estantería/cuadrícula, Biblioteca, Plataformas, Descargas, Sincronizar, Configuración, la ficha de detalle y los diálogos (incluidos selectores de carpeta y menús).

En escritorio, la navegación con teclado (Tab / flechas / Enter / Esc) usa el mismo anillo de foco visible en el rail, listas, tarjetas y acciones del detalle; **Esc** cierra la ficha del juego. Compose Desktop no expone la entrada de mando sin dependencias nativas, así que el mando en escritorio queda fuera de alcance a propósito — no se añadieron librerías de gamepad y Android sigue siendo el objetivo principal.

Ambas plataformas comparten el mismo lenguaje de foco en claro y oscuro. Puedes reproducir el flujo de teclas de Android con [`scripts/gamepad-smoke.sh`](scripts/gamepad-smoke.sh) (`adb shell input keyevent KEYCODE_*`).

### Acceso, privacidad y actualizaciones

- **Acceso con QR** usando la autorización de dispositivos de RomM: escribe la URL de tu servidor, escanea el QR con el móvil (o abre la página de aprobación en un navegador donde ya tengas la sesión de RomM iniciada), aprueba el dispositivo y listo. Sin contraseña y sin copiar ningún token de API, y sigue funcionando detrás de proxys OAuth tipo Authentik/Authelia. El token queda ligado al dispositivo y se puede revocar desde los dispositivos conectados de RomM; en Android se guarda en almacenamiento cifrado.
- **Sin telemetría, sin analytics, sin cuentas de terceros.** Tus datos van entre tu dispositivo y tu servidor.
- Comprobación de actualizaciones desde GitHub Releases: en Android la app descarga el APK y lanza el instalador; en Linux te indica el AppImage.
- Interfaz en inglés y español.

### Emuladores soportados para sincronizar saves

| Plataforma | Emulador por defecto | Alternativas |
|---|---|---|
| Retro (NES–N64, GBA, PSX, arcade…) | RetroArch | |
| Nintendo DS | melonDS | RetroArch |
| PSP | PPSSPP | RetroArch |
| PS2 | ARMSX2 / AetherSX2 / NetherSX2 | RetroArch |
| PS3 | ARMSX3 | RetroArch |
| GameCube / Wii | Dolphin | RetroArch |
| Nintendo 3DS | Azahar | RetroArch |
| Wii U | Cemu | |
| Switch | Eden | |
| Xbox | hakuX | |
| Juegos nativos de Android | carpeta por juego | |

> PS2 necesita activar **Folder Memory Card** en el emulador para sincronizar por juego.

## Primeros pasos

### 1. Instalar

| Plataforma | Descarga desde [Releases](https://github.com/davidadrianrg/atril/releases/latest) | Notas |
|---|---|---|
| **Android** | `Atril-vX.Y.Z-android.apk` | Android 8.0 o superior. Permite «Instalar apps desconocidas» una vez si quieres actualizaciones desde la app. |
| **Linux x86_64** | `Atril-vX.Y.Z-linux-x86_64.AppImage` | SteamOS, Steam Deck, la mayoría de PCs |
| **Linux aarch64** | `Atril-vX.Y.Z-linux-aarch64.AppImage` | Raspberry Pi 5, handhelds ARM |

```bash
chmod +x Atril-v*-linux-x86_64.AppImage
./Atril-v*-linux-x86_64.AppImage
```

El AppImage lleva el runtime Java dentro (~70 MB), así que no hay nada más que instalar. Si tu sistema no tiene FUSE, ejecútalo con `APPIMAGE_EXTRACT_AND_RUN=1 ./Atril-...AppImage`.


> **¿Vienes de RomM Sync?** El identificador de paquete de Android cambió de `es.davidrg.rommsync` a `es.davidadrianrg.atril`, así que Android trata Atril como una app nueva y no se instalará encima de la antigua RomM Sync. Desinstala RomM Sync, instala Atril y vuelve a conectar tu servidor (el acceso con QR lleva unos segundos). Los datos internos de la app antigua (ajustes, historial de descargas, metadatos de copias locales) empiezan de cero; tus ROMs y partidas en disco y en el servidor RomM no se tocan.

### 2. Conectar tu servidor

1. Abre **Ajustes → Servidor RomM** y escribe la URL de tu servidor (`https://romm.ejemplo.com`).
2. Pulsa **Conectar con QR**. Escanea el código con otro dispositivo, o pulsa **Abrir la página de aprobación en el navegador** en el dispositivo donde tengas la sesión de RomM iniciada.
3. Aprueba el dispositivo en RomM. La app recibe su token y muestra **Servidor configurado**.
4. Elige tu carpeta de ROMs (por ejemplo `/storage/emulated/0/ROMs` en Android) y concede **Acceso a todos los archivos** para que la app escriba donde leen tus emuladores.

**Requisitos**: Android 8.0+ o Linux x86_64/aarch64. RomM **4.9+** para sincronizar saves y un servidor con **autorización de dispositivos** para el acceso con QR (la app te lo dice claramente si el servidor es antiguo). En Android la app también pide permiso de notificaciones (progreso de descargas y sync en segundo plano) y, opcionalmente, quedar excluida de la optimización de batería para que la sincronización periódica no se corte.

<details>
<summary><b>¿Por qué acceso con QR y no contraseña o token de API?</b></summary>

Atril usa el flujo de autorización de dispositivos de RomM: apruebas el dispositivo desde una sesión web de RomM ya iniciada. La app nunca ve tu contraseña y no hay que copiar ningún token a mano, así que sigue funcionando detrás de proxys OAuth/OIDC (Authentik, Authelia…), donde los clientes no-web suelen romperse con redirecciones y tokens CSRF. El token emitido queda ligado a un dispositivo y se puede revocar desde los dispositivos conectados de RomM.
</details>

<details>
<summary><b>Permisos que usa y para qué</b></summary>

| Permiso | Motivo |
|---|---|
| Acceso a todos los archivos | Escribir ROMs y metadatos en las carpetas que leen los emuladores |
| Instalar apps desconocidas | Solo para las actualizaciones desde la app: instala el APK que ella misma descarga |
| Notificaciones | Progreso de descargas y sincronización en segundo plano |
| Ignorar optimización de batería | Mantener viva la sincronización periódica |
| Internet | Hablar con tu servidor RomM y comprobar si hay actualizaciones en GitHub |
</details>

## Compilar desde el código

```bash
git clone https://github.com/davidadrianrg/atril.git
cd atril
./gradlew :app:assembleDebug                              # app/build/outputs/apk/debug/app-debug.apk
./gradlew :desktop:packageReleaseUberJarForCurrentOS     # desktop/build/compose/jars/
```

Requisitos: JDK 17 y Android SDK (API 35) para la app Android; para la de escritorio basta con JDK 17. Para firmar tu propia release, crea `keystore.properties` en la raíz (está en `.gitignore`):

```properties
storeFile=/ruta/a/tu.keystore
storePassword=***
keyAlias=***
keyPassword=***
```

Lanza la batería de tests con:

```bash
./gradlew :core:test :desktop:test testDebugUnitTest
```

### Arquitectura

Monorepo con tres módulos Gradle; toda la lógica de negocio vive en `core` y la comparten Android y escritorio:

```
core/src/main/kotlin/es/davidadrianrg/atril/core/   # JVM puro — compartido Android + escritorio
├── auth/          # Autorización de dispositivos de RomM + codificación QR (ZXing)
├── remote/        # Retrofit + OkHttp: API de RomM, Device Sync Protocol, navegación de ROMs
├── sync/          # SyncEngine, políticas de conflicto, handlers por emulador, backups
├── download/      # Descarga en streaming, reanudación, extracción de zip, verificación de hashes
├── library/       # Agrupado multidisco y emparejamiento de ROMs
├── upload/        # Subida de juegos a RomM
├── i18n/          # Textos en inglés / español
└── util/

app/src/main/java/es/davidadrianrg/atril/           # Android — Jetpack Compose (Material 3)
├── data/          # Room, DataStore + preferencias cifradas, repositorios, workers
├── download/      # Orquestación de descargas con WorkManager
├── ui/            # Pantallas, diálogos, view models
└── util/

desktop/src/main/kotlin/es/davidadrianrg/atril/desktop/   # Linux — Compose Desktop
├── DesktopUi.kt, GameDetail.kt, QrLoginDialog.kt      # UI
├── DesktopAppState.kt, DesktopSyncCoordinator.kt      # Estado + adaptador de sync
├── DownloadEngine.kt, DesktopLibrary.kt, DesktopConfig.kt
└── ...
```

- **Stack común**: Kotlin · Coroutines · Retrofit/OkHttp · Moshi · Compose (Material 3 en Android, Compose Desktop en Linux)
- **Android**: Room · WorkManager · DataStore · EncryptedSharedPreferences · Coil
- **Escritorio**: AppImage con runtime Java jlinkeado
- **Tests**: unitarios en `core/src/test`, `desktop/src/test` y `app/src/test`

### Releases

Cada push a `master` ejecuta dos workflows de GitHub Actions: uno compila el APK firmado (R8) y otro compila los AppImage x86_64 y aarch64. Ambos adjuntan sus ficheros a la GitHub Release cuyo tag coincide con `versionName` en `app/build.gradle.kts` (por ejemplo `0.9.2` → `v0.9.2`); el `versionCode` interno usa el número de ejecución del workflow, que siempre crece. Volver a publicar la misma versión reemplaza su release. El APK de release se firma con una clave fija para que las actualizaciones se instalen sobre la versión anterior — guarda copia de ese keystore.

## Contribuir

1. Haz fork y crea una rama (`feat/mi-cosa`).
2. Asegúrate de que `./gradlew :core:test :desktop:test testDebugUnitTest` está en verde.
3. Abre una PR a `master` — CI debe pasar.

Errores, ideas y PRs son bienvenidos en [Issues](https://github.com/davidadrianrg/atril/issues).

## Licencia

MIT. Atril es un cliente no oficial y no está afiliado al proyecto RomM.
