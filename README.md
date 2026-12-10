# Mega Equalizer

Ecualizador de audio para Android, en español, pensado desde el principio para funcionar con lectores de pantalla como TalkBack. Sin anuncios, sin cuentas y sin recopilación de datos.

Mega Equalizer permite asignar perfiles a dispositivos de audio y, de forma opcional, a aplicaciones. La aplicación del efecto depende de las sesiones, rutas y efectos que exponga el firmware Android; las asignaciones no garantizan procesamiento independiente por salida física.

## Características

- **Accesible con TalkBack**: etiquetas claras, descripciones de estado, objetivos táctiles grandes, navegación por encabezados y anuncios hablados al guardar o asignar.
- **Presets configurables de 3 a 32 bandas**: 20 Hz a 20 kHz, ganancia de −12,0 dB a +12,0 dB en pasos de 0,5 dB, preamp, plantillas rápidas y controles accesibles.
- **Importación y exportación `.pbmeq` / `.bpbmeq`**: comparte presets individuales o paquetes, importa archivos compatibles y copia los presets al portapapeles. Los presets antiguos se migran automáticamente.
- **Respaldo completo `.stnmeq`**: conserva presets, preferencias y asignaciones de dispositivos.
- **Perfiles asignables a salidas detectadas**:
  - altavoz del teléfono;
  - auriculares o entrada auxiliar cableados;
  - USB;
  - HDMI;
  - Bluetooth: categoría completa o dispositivos Bluetooth concretos, conectados o emparejados;
  - otros dispositivos;
  - comodín «Cualquier dispositivo».
- **Persistencia por dispositivo**: cada asignación guarda el nombre, el tipo, la dirección y los detalles de la salida. El preset se vuelve a aplicar cuando ese dispositivo regresa, aunque esté desconectado durante un tiempo. La pantalla **Dispositivos recordados** permite revisarlos y reasignarlos.
- **Prioridad clara**: salida concreta → categoría → «Cualquier dispositivo» → sin efecto.
- **Dispositivos organizados**: salidas conectadas, categorías generales, dispositivos Bluetooth y dispositivos recordados aparecen en grupos separados.
- **Enrutamiento honesto**: la lista enumera dispositivos conectados, no revela qué salida física usa cada pista. Android asocia `AudioEffect` a sesiones de audio y el efecto global de sesión 0 está obsoleto; una app normal no puede garantizar un ecualizador distinto por cada salida ni procesar rutas directas/offload que el firmware omite.
- **Efecto global**: usa DynamicsProcessing desde Android 9 o el Equalizer del sistema en Android 5–8.1 cuando el firmware otorga un efecto activo. Se comprueba que el efecto quede habilitado; esto no puede detectar si el hardware lo evita.
- **Vibración por preset (opcional)**: cada preset tiene su propia casilla «Vibración con este preset» en el editor. Viene apagada en todos, y como el preset se asigna a cada salida, la vibración sigue al preset. Nunca vibra con un altavoz Bluetooth ni durante llamadas, y usa `HapticGenerator` (Android 12 o superior) sobre la misma sesión global del ecualizador. El efecto solo existe mientras el preset con vibración está sonando.
- **Cobertura total (opcional)**: descubre sesiones activas mediante ADB inalámbrico, Shizuku o root y aplica efectos por sesión según la ruta que informa el sistema. Ayuda con aplicaciones compatibles, pero depende de los permisos, del reproductor y del firmware.
- **Perfiles por aplicación (opcionales y experimentales)**: usan el servicio de accesibilidad para detectar el paquete en primer plano y mantener activo el motor global.
- **Servicio persistente**: bucle de salud cada 20 segundos, vigilancia desde accesibilidad cada 15 segundos, recuperación tras reinicios y actualizaciones, y reinicio automático si Android lo detiene.
- **Servicio en primer plano**: muestra el preset activo en una notificación y permite desactivar la ecualización sin abrir la app.
- **Permisos centralizados**: consulta el estado y abre los ajustes del sistema para notificaciones, Bluetooth, accesibilidad, batería e instalación de actualizaciones.
- **Actualizaciones accesibles**: se comprueban únicamente al abrir la app, muestran el registro de cambios y las arquitecturas del dispositivo, eligen el APK correcto, verifican SHA-256 y abren el instalador del sistema. TalkBack anuncia el progreso de la descarga y se muestra un diálogo al terminar.
- **Novedades una sola vez**: al abrir por primera vez una versión recién instalada se muestra su registro de cambios.
- **Tema claro, oscuro o automático**.

## Requisitos

- Android 5.0 (API 21) o superior. En Android 5.0–6.0 la detección de salidas se basa en las API heredadas del sistema y puede no distinguir todas las rutas simultáneas; Android 6.0+ notifica cambios de dispositivos y Android 9+ usa `DynamicsProcessing`.
- La **Cobertura total** requiere configurar ADB inalámbrico, conceder permiso a Shizuku o usar root. ADB inalámbrico requiere Android 11+; Shizuku también puede iniciarse por los métodos ADB compatibles con el dispositivo.
- Para instalar actualizaciones descargadas por la app, Android pedirá permitir la instalación de apps desconocidas para Mega Equalizer. La instalación siempre la confirma el usuario; no se puede instalar en silencio sin ser propietario del dispositivo.

## Compatibilidad del audio y diagnóstico

Wavelet documenta que algunos reproductores requieren habilitar su ecualizador del sistema (MusicFX) y que la detección de sesiones puede depender del reproductor y del fabricante. Para Bluetooth, prueba activar **“Disable Bluetooth A2DP hardware offload”** en Opciones de desarrollador (esa opción desactiva el offload A2DP); si sigue sin cambiar, prueba 48 kHz o SBC. Algunos DAC externos y las rutas directas pueden no aceptar efectos del sistema. Android 15+ también tiene diferencias de implementación AIDL HAL entre fabricantes.

Referencias: [AudioEffect de Android](https://developer.android.com/reference/android/media/audiofx/AudioEffect) · [Wavelet: configuración del reproductor](https://pittvandewitt.github.io/Wavelet/Configuration/) · [Wavelet: ajustes y detección de sesiones](https://pittvandewitt.github.io/Wavelet/Settings/) · [Wavelet: solución de problemas Bluetooth/DAC](https://pittvandewitt.github.io/Wavelet/Troubleshooting/).

## Instalación

Descarga el APK desde la página de [Releases](https://github.com/angelonmx/mega-equalizer/releases):

| Archivo | Arquitectura | Cuándo usarlo |
| --- | --- | --- |
| `mega-equalizer-2.0.8-arm64-v8a.apk` | ARM de 64 bits | La mayoría de teléfonos actuales |
| `mega-equalizer-2.0.8-armeabi-v7a.apk` | ARM de 32 bits | Teléfonos antiguos o de gama baja |
| `mega-equalizer-2.0.8-universal.apk` | ARM64, ARMv7 y x86_64 | Emuladores o si no estás seguro de tu arquitectura |

Puedes consultar la arquitectura de tu teléfono en **Ajustes → Acerca del teléfono → Información del procesador**, o instalar la versión universal.

### Actualizaciones entre arquitecturas

La app detecta su arquitectura real mediante la biblioteca nativa `libmega_abi.so`. Si instalaste la versión universal en un teléfono ARM64, la próxima actualización descargará automáticamente el APK `arm64-v8a`, no otro universal. Lo mismo ocurre con ARMv7.

Cada actualización se verifica antes de instalarse:

1. SHA-256 del archivo descargado;
2. nombre del paquete;
3. `versionCode` esperado.

### Actualizaciones con TalkBack

El diálogo de actualización muestra el registro de cambios, la arquitectura del dispositivo, la arquitectura instalada y la arquitectura que se descargará. Durante la descarga, una notificación en primer plano muestra el porcentaje y los tamaños descargado y total; TalkBack anuncia el inicio, el progreso (como mínimo cada 10 % o cada 20 segundos), la finalización y los errores. La descarga se puede cancelar desde la notificación.

Al terminar la verificación se muestra un diálogo para abrir el instalador de Android. La primera vez que se abre la versión recién instalada aparece una sola vez su registro de cambios; las instalaciones nuevas no muestran ese aviso.

### Verificar la firma

Todos los APK publicados se firman con la misma clave. Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```

También puedes comprobarlo con Android SDK Build Tools:

```bash
apksigner verify --print-certs mega-equalizer-2.0.8-arm64-v8a.apk
```

## Primeros pasos

Al iniciar la app por primera vez, Android solicitará los permisos runtime de notificaciones y Bluetooth cuando sean necesarios. Los accesos especiales (como accesibilidad o batería) se conceden manualmente en **Ajustes → Permisos**. Una instalación nueva deja la ecualización activada de forma predeterminada.

1. Abre **Presets** y crea uno con el botón **Crear preset**.
2. Ajusta el preamp y las bandas. Los botones `−` y `+` permiten cambios precisos; los controles deslizantes son más rápidos.
3. Entra en **Dispositivos** y elige a qué salida se aplica el preset. También puedes asignarlo desde el editor del preset.
4. En **Ajustes**, activa **Activar ecualización** si está desactivada.
5. Si la salida actual no tiene preset, el estado lo indicará y no se aplicará ningún efecto.

### Prioridad de asignaciones

```text
Salida de audio concreta (altavoz, USB, HDMI, Bluetooth, etc.)
        ↓
Categoría de la salida
        ↓
Cualquier dispositivo
        ↓
Sin efecto
```

Una asignación concreta siempre gana. «Sin preset» en un nivel inferior no anula un preset de un nivel superior; para dejar una salida sin efecto, no asignes nada en ningún nivel que la afecte.

Cada salida concreta se identifica por su nombre, su tipo y su dirección. La asignación y esos datos se guardan localmente, de modo que el preset se recupera cuando el dispositivo vuelve a conectarse.

### Perfiles por aplicación

Los perfiles por aplicación son **opcionales y experimentales**:

1. Activa el servicio de accesibilidad de Mega Equalizer en los ajustes de Android.
2. Activa **Perfiles por aplicación** en la pantalla **Aplicaciones**.
3. Elige una app y asígnale un preset, «Usar el preset del dispositivo» o «No aplicar ningún efecto».

El servicio de accesibilidad solo recibe el nombre del paquete de la ventana activa y mantiene activo el motor global. No lee el contenido de la pantalla, no usa captura de pantalla y no envía información a Internet. El motor global se aplica a toda la mezcla, así que también cubre el audio de accesibilidad y TalkBack cuando el dispositivo lo permite.

## Cómo funciona el audio

Mega Equalizer intenta, en este orden:

1. **DynamicsProcessing** global con el número de bandas configurado (3–32, Android 9+);
2. **Equalizer** del sistema Android sobre la mezcla global;
3. efectos de sesión para reproductores que abren sesiones de efectos de audio compatibles.

Los efectos globales se aplican a la mezcla completa del dispositivo: audio multimedia, notificaciones, llamadas y el canal de accesibilidad que usa TalkBack. Dependen del fabricante: algunos teléfonos limitan o bloquean los efectos sobre la mezcla global; en esos casos la app lo indica y puede seguir funcionando con reproductores compatibles. El ecualizador no puede procesar audio de apps que no exponen una sesión de audio al sistema.

### Cobertura total

La cobertura total es opcional. Sirve para equipos en los que el efecto global no procesa llamadas, alarmas, notificaciones o canales del fabricante. Mega Equalizer consulta las sesiones de audio activas y crea un efecto propio para cada una, sin grabar el audio ni analizar su contenido.

- **Automático (recomendado)**: mantiene el efecto global para toda la mezcla y añade efectos por sesión solo a llamadas y canales de voz.
- **Solo por sesión (avanzado)**: libera el efecto global y aplica un ecualizador a cada sesión descubierta. Los sonidos sin sesión propia y los sonidos muy cortos pueden quedar sin cubrir.

La app consulta las sesiones cada 5 segundos mientras el servicio está encendido, reutiliza los efectos de las sesiones conocidas y los libera cuando la sesión termina.

#### Método ADB inalámbrico (sin root)

1. Activa **Opciones de desarrollador → Depuración inalámbrica**.
2. Toca **Emparejar dispositivo con código**.
3. En Mega Equalizer, abre **Ajustes → Cobertura total**, elige **ADB inalámbrico** y escribe el puerto de emparejamiento y el código de 6 dígitos.
4. Escribe el puerto de conexión que aparece en la pantalla principal de Depuración inalámbrica.
5. Pulsa **Emparejar y conectar**.

Mega Equalizer conecta solo con `127.0.0.1`, la interfaz local del propio equipo; no acepta conexiones de la red ni las abre. La identidad ADB (clave RSA y certificado) se genera en el dispositivo y se guarda en el almacenamiento privado de la app. Una sola conexión persistente ejecuta `dumpsys audio` en un bucle y entrega las instantáneas a la app; si la depuración se reinicia o la conexión falla, la app vuelve a intentarlo.

El puerto de conexión cambia si reinicias el equipo o desactivas la depuración inalámbrica. En ese caso vuelve a escribir el puerto actual y pulsa **Probar conexión**.

ADB otorga acceso de nivel shell al dispositivo. Actívalo solo mientras uses esta función y desactiva la depuración inalámbrica cuando no la necesites. Para más detalles, consulta [PRIVACY.md](PRIVACY.md).

#### Método Root (avanzado)

En equipos rooteados, el método **Root (avanzado)** ejecuta `su -c dumpsys audio` para obtener la lista de sesiones. No instala nada ni modifica archivos del sistema. El superusuario puede pedir permiso la primera vez.

#### Límites

- Ninguna app normal puede autoconcederse `MODIFY_AUDIO_ROUTING`; por eso la cobertura total necesita ADB o root.
- Algunos fabricantes limitan la creación de efectos por sesión o los aplican después de la ruta de audio. La app intenta `DynamicsProcessing` y recurre al `Equalizer` del sistema cuando no está disponible.
- Los sonidos sin sesión de audio propia y los sonidos muy cortos pueden quedar fuera del modo Solo por sesión.

### Permanencia del servicio

Mega Equalizer intenta que el motor nunca se quede apagado mientras la ecualización esté activa:

- el servicio en primer plano devuelve `START_STICKY`;
- un bucle interno comprueba y reaplica el efecto cada 20 segundos;
- el servicio de accesibilidad, si está activo, refresca el motor cada 15 segundos;
- un trabajo periódico de `JobScheduler` y un receptor de arranque lo recuperan después de reinicios o actualizaciones;
- si Android pierde el control del efecto, se vuelve a crear y aplicar automáticamente.

Los fabricantes con gestores de batería muy agresivos pueden seguir limitando la ejecución en segundo plano; en ese caso conviene excluir Mega Equalizer de la optimización de batería.

## Privacidad

Mega Equalizer no recopila datos, no muestra anuncios y no requiere una cuenta. Todo se guarda localmente. La única conexión a Internet es la comprobación de actualizaciones al abrir la app, que consulta GitHub Releases. La cobertura total usa una conexión local con la depuración inalámbrica del propio dispositivo (`127.0.0.1`) o el acceso root, nunca servidores externos. Más detalles en [PRIVACY.md](PRIVACY.md).

## Compilar

### Requisitos

- JDK 17.
- Android SDK Platform 36 y Build Tools recientes.
- Gradle se descarga automáticamente mediante el wrapper incluido.

### Depuración

```bash
./gradlew assembleDebug
```

El APK de depuración usa el sufijo de paquete `.debug` y puede convivir con la versión de release.

### Release firmado

Crea `keystore.properties` en la raíz (está ignorado por Git):

```properties
storeFile=C:/ruta/a/tu_firma.keystore
storePassword=TU_CONTRASEÑA
keyAlias=TU_ALIAS
keyPassword=TU_CONTRASEÑA_DE_CLAVE
```

O define las variables de entorno:

- `MEGA_KEYSTORE_FILE`
- `MEGA_KEYSTORE_PASSWORD`
- `MEGA_KEY_ALIAS`
- `MEGA_KEY_PASSWORD`

Después:

```bash
./gradlew assembleRelease
```

Salidas:

```text
app/build/outputs/apk/release/app-arm64-v8a-release.apk
app/build/outputs/apk/release/app-armeabi-v7a-release.apk
app/build/outputs/apk/release/app-universal-release.apk
```

### Bibliotecas nativas

`libmega_abi.so` solo identifica la arquitectura instalada. Los binarios precompilados ya están en `app/src/main/jniLibs/`. Para regenerarlos con el NDK:

```powershell
./scripts/build-native-libs.ps1
```

## Publicar una versión

1. Actualiza `VERSION_NAME` y `VERSION_CODE` en `version.properties`.
2. Actualiza `CHANGELOG.md` y `RELEASE_NOTES.md`.
3. Crea un tag y súbelo:

```bash
git tag v2.0.1
git push origin v2.0.1
```

El workflow `.github/workflows/release.yml` compila y firma los tres APK, genera `version.json` con sus SHA-256 y publica el release en GitHub. La app consulta:

```text
https://github.com/angelonmx/mega-equalizer/releases/latest/download/version.json
```

Secretos necesarios en GitHub Actions:

- `MEGA_KEYSTORE_BASE64`: keystore codificado en base64;
- `MEGA_KEYSTORE_PASSWORD`;
- `MEGA_KEY_ALIAS`;
- `MEGA_KEY_PASSWORD`.

El keystore y las contraseñas nunca se guardan en el repositorio.

## Estructura del proyecto

```text
app/src/main/java/com/angelonmx/megaequalizer/
├── audio/          Detección de rutas y motor de efectos
├── coverage/       Descubrimiento de sesiones por ADB o root y cobertura total
├── data/           Presets, asignaciones, perfiles y estado
├── service/        Servicio en primer plano
├── accessibility/  Detección del paquete en primer plano y vigilancia del motor
├── update/         Comprobación, descarga y verificación de APK
├── ui/             Adaptadores y controles accesibles
└── util/           Accesibilidad, hash y ABI
app/src/main/assets/ Texto completo de la licencia GPL v3, avisos de terceros y novedades empaquetadas
scripts/             Metadatos del release y bibliotecas nativas
```

## Licencia

Mega Equalizer se distribuye bajo la **GNU General Public License, versión 3 o posterior** (GPLv3). Consulta [LICENSE](LICENSE).

Incluye bibliotecas de terceros con sus propias licencias; consulta [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) o la pantalla **Ajustes → Licencias** dentro de la app.

## Aviso

Mega Equalizer no está afiliado a Google ni a Android. «Android» es una marca de Google LLC.
