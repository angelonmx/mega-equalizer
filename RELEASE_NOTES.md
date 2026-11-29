# Mega Equalizer 2.0

Esta versión añade ecualización simultánea de varias salidas de audio y mejora la cobertura de llamadas, accesibilidad y dispositivos Bluetooth.

## Lo más importante

- **Varias salidas de audio a la vez**: Mega Equalizer detecta todas las salidas conectadas (altavoz, auriculares, USB, HDMI, Bluetooth y otras) y aplica a cada una el preset que tenga asignado. Funciona con equipos que reproducen sonido independiente en dos salidas, por ejemplo el altavoz del teléfono y un altavoz Bluetooth.
- **Sin doble ecualización**: cuando dos salidas conectadas usan presets distintos, el efecto global de la sesión 0 se desactiva y cada salida se ecualiza mediante su propio efecto por sesión.
- **Preset correcto en Cobertura total**: el análisis de `dumpsys audio` ahora identifica la salida de cada sesión (tipo de dispositivo y dirección Bluetooth). Cada sesión recibe el preset de su salida real, no el de la salida principal.
- **Llamadas y TalkBack**: la estrategia de accesibilidad se ecualiza con el preset del altavoz, y las llamadas con el preset de su salida (por ejemplo, Bluetooth).
- **Receptores de sesiones**: los reproductores que anuncian su sesión de audio reciben el preset de la primera salida conectada, con el altavoz como respaldo.
- **Batería**: nuevo permiso para solicitar la exención de optimizaciones de batería desde Ajustes y evitar que el sistema detenga el servicio.
- **Documentación y avisos de terceros** actualizados para 2.0.

## Cómo funciona la ecualización de varias salidas

1. Conecta dos o más salidas de audio, por ejemplo el altavoz del teléfono y un altavoz Bluetooth.
2. Asigna un preset a cada salida en **Dispositivos**.
3. Mega Equalizer aplica cada preset a su salida. Si los presets son distintos, usa efectos por sesión para no aplicar el mismo ecualizador a todas las salidas.

En **Cobertura total**, el preset se elige según la salida detectada para cada sesión. Así, una llamada por Bluetooth usa el preset Bluetooth y TalkBack usa el preset del altavoz.

## Requisitos y límites

- **Android 8.1 (API 27) o superior**.
- La **Cobertura total** por ADB necesita Android 11 o superior para el emparejamiento inalámbrico. En Android 8.1–10 se puede usar root o un puerto 5555 ya autorizado.
- Shizuku es opcional y debe estar instalado, activo y autorizado para Mega Equalizer.
- La cobertura total depende de que Android y el fabricante permitan crear efectos sobre cada sesión o estrategia. Algunos dispositivos bloquean efectos en sesiones de accesibilidad.
- Ninguna app normal puede autoconcederse `MODIFY_AUDIO_ROUTING`; Shizuku o root son las vías privilegiadas. Mega Equalizer nunca eleva privilegios por su cuenta.
- Los sonidos que no crean una sesión de audio propia y los sonidos muy cortos pueden quedar sin ecualizar.

## Actualización desde 1.6.1

`versionCode` 2000. La app comprueba la actualización al abrirse, elige el APK de la arquitectura real del dispositivo y verifica el SHA-256, el nombre del paquete y el `versionCode` antes de ofrecer la instalación. Los presets, asignaciones, dispositivos y ajustes existentes se conservan. La firma es la misma que en versiones anteriores.

## APK incluidos

| Archivo | Arquitectura |
| --- | --- |
| `mega-equalizer-2.0-arm64-v8a.apk` | ARM de 64 bits (recomendado) |
| `mega-equalizer-2.0-armeabi-v7a.apk` | ARM de 32 bits |
| `mega-equalizer-2.0-universal.apk` | ARM64, ARMv7 y x86_64 |

El release incluye además `version.json` con los SHA-256 de los tres APK.

## Notas

- La instalación de una actualización siempre la confirma el usuario mediante el instalador de Android.
- El servicio de accesibilidad es opcional y no lee la pantalla ni el contenido: solo recibe el nombre del paquete en primer plano y mantiene activo el motor.
- Para que TalkBack anuncie el progreso, el lector de pantalla debe estar activo durante la descarga.
- Los avisos de licencias de terceros están disponibles dentro de la app, en **Ajustes → Licencias**. Mega Equalizer se distribuye bajo **GNU GPL v3 o posterior**.

## Verificación de firma

Huella SHA-256 del certificado:

```text
4E:51:69:88:53:8B:3D:20:A8:FE:9B:F4:0A:14:ED:D4:E2:77:FE:EE:97:27:5A:AC:87:4F:0D:E4:95:57:87:17
```
